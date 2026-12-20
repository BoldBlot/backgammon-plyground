/*
 * pool_prio_check.c -- host check for PureTD persistent worker pool thread priorities.
 *
 * Runs two multi-threaded evaluations sequentially on two separate caller threads (A then B)
 * with specified nice values, and records the nice value (from /proc/self/task/<tid>/stat
 * field 19) of every worker thread active during each job.
 *
 * Usage: pool_prio_check <puretd asset dir> <first_nice> <second_nice> [threads]
 * Environment: PTDF_POOL=1 (default, persistent pool) or PTDF_POOL=0 (per-call threads).
 */
#define _GNU_SOURCE
#include <dirent.h>
#include <errno.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <sys/syscall.h>
#include <time.h>
#include <unistd.h>

#include "ptd.h"

#define MAX_WORKERS 32

typedef struct {
    pid_t tid;
    int nice_val;
    long long ctxt;
} WorkerInfo;

typedef struct {
    const ptd_engine *e;
    const BoardState *posts;
    int n_posts;
    int target_nice;
    int want_workers;
    atomic_int state;          /* 0 = init, 1 = ready for baseline, 2 = running job, 3 = done */
    atomic_int sampled;        /* set by main once all workers are seen in one scan */
    pid_t caller_tid;
    int caller_nice;
    int setprio_err;
} JobArg;

static pid_t cur_tid(void) {
    return (pid_t)syscall(SYS_gettid);
}

/* Reads field 19 (nice) of /proc/self/task/<tid>/stat. Returns 0 on success. */
static int read_proc_nice(pid_t tid, int *nice_out) {
    char path[64], buf[512];
    snprintf(path, sizeof path, "/proc/self/task/%d/stat", (int)tid);
    FILE *f = fopen(path, "r");
    if (!f) return -1;
    size_t n = fread(buf, 1, sizeof buf - 1, f);
    fclose(f);
    if (n == 0) return -1;
    buf[n] = '\0';
    /* Field 2 (comm) is in parentheses and may contain spaces; skip past the last ')'. */
    char *p = strrchr(buf, ')');
    if (!p) return -1;
    p++;
    /* After ')': field 3 is state; skip 16 whitespace-delimited fields (3..18) to reach field 19 (nice). */
    for (int field = 3; field < 19; field++) {
        while (*p == ' ' || *p == '\t') p++;
        if (!*p) return -1;
        while (*p && *p != ' ' && *p != '\t') p++;
    }
    while (*p == ' ' || *p == '\t') p++;
    if (!*p) return -1;
    char *end = NULL;
    long v = strtol(p, &end, 10);
    if (end == p) return -1;
    *nice_out = (int)v;
    return 0;
}

/* Reads voluntary + nonvoluntary context switches from /proc/self/task/<tid>/status. */
static int read_proc_ctxt(pid_t tid, long long *ctxt_out) {
    char path[64], line[256];
    snprintf(path, sizeof path, "/proc/self/task/%d/status", (int)tid);
    FILE *f = fopen(path, "r");
    if (!f) return -1;
    long long total = 0;
    int found = 0;
    while (fgets(line, sizeof line, f)) {
        long long v = 0;
        if (sscanf(line, "voluntary_ctxt_switches: %lld", &v) == 1 ||
            sscanf(line, "nonvoluntary_ctxt_switches: %lld", &v) == 1) {
            total += v;
            found++;
        }
    }
    fclose(f);
    if (found < 2) return -1;
    *ctxt_out = total;
    return 0;
}

static int cmp_worker(const void *a, const void *b) {
    const WorkerInfo *wa = a, *wb = b;
    return (wa->tid > wb->tid) - (wa->tid < wb->tid);
}

/* Scans /proc/self/task for threads other than exclude1 and exclude2.
 * When base is non-NULL, keeps only threads newly created since base or whose context-switch count increased. */
static int scan_workers(pid_t exclude1, pid_t exclude2,
                        const WorkerInfo *base, int n_base,
                        WorkerInfo *out, int max_out) {
    DIR *d = opendir("/proc/self/task");
    if (!d) return -1;
    int count = 0;
    struct dirent *de;
    while ((de = readdir(d)) != NULL) {
        if (de->d_name[0] < '0' || de->d_name[0] > '9') continue;
        pid_t tid = (pid_t)atoi(de->d_name);
        if (tid == exclude1 || tid == exclude2) continue;
        int nv = 0;
        long long ctxt = 0;
        if (read_proc_nice(tid, &nv) != 0 || read_proc_ctxt(tid, &ctxt) != 0) continue;
        if (base) {
            int found = 0, active = 0;
            for (int i = 0; i < n_base; i++) {
                if (base[i].tid == tid) {
                    found = 1;
                    active = (ctxt > base[i].ctxt);
                    break;
                }
            }
            if (found && !active) continue;
        }
        if (count < max_out) {
            out[count].tid = tid;
            out[count].nice_val = nv;
            out[count].ctxt = ctxt;
            count++;
        }
    }
    closedir(d);
    if (count > 1) qsort(out, (size_t)count, sizeof out[0], cmp_worker);
    return count;
}

static void *caller_thread(void *arg) {
    JobArg *j = arg;
    pid_t tid = cur_tid();
    j->caller_tid = tid;
    j->setprio_err = 0;
    if (j->target_nice != 0) {
        if (setpriority(PRIO_PROCESS, (id_t)tid, j->target_nice) != 0) j->setprio_err = errno;
    }
    errno = 0;
    j->caller_nice = getpriority(PRIO_PROCESS, (id_t)tid);
    ptd_cache_clear();
    atomic_store(&j->state, 1);
    while (atomic_load(&j->state) == 1) {
        struct timespec ts = {0, 200000};
        nanosleep(&ts, NULL);
    }

    float out[64 * 5];
    for (int iter = 0; iter < 30; iter++) {
        if (iter > 0) ptd_cache_clear();
        ptd_post_probs(j->e, j->posts, j->n_posts, 2, out);
        if (atomic_load(&j->sampled)) break;
    }

    atomic_store(&j->state, 3);
    return NULL;
}

static int run_job(const ptd_engine *e, const BoardState *posts, int n_posts, int target_nice,
                   int *caller_nice_out, WorkerInfo *workers_out, int *n_workers_out) {
    pid_t main_tid = cur_tid();
    JobArg arg = {
        .e = e,
        .posts = posts,
        .n_posts = n_posts,
        .target_nice = target_nice,
        .want_workers = e->threads - 1,
    };
    atomic_init(&arg.state, 0);
    atomic_init(&arg.sampled, 0);

    pthread_t th;
    if (pthread_create(&th, NULL, caller_thread, &arg) != 0) return -1;

    while (atomic_load(&arg.state) == 0) {
        struct timespec ts = {0, 200000};
        nanosleep(&ts, NULL);
    }

    /* Let workers from an earlier job finish parking before taking the baseline snapshot. */
    struct timespec settle = {0, 20000000};
    nanosleep(&settle, NULL);
    WorkerInfo base[MAX_WORKERS * 2];
    int n_base = scan_workers(main_tid, arg.caller_tid, NULL, 0, base, MAX_WORKERS * 2);
    if (n_base < 0) n_base = 0;
    atomic_store(&arg.state, 2);

    int best_n = 0, full_scans = 0;
    WorkerInfo best[MAX_WORKERS], cur[MAX_WORKERS];
    while (atomic_load(&arg.state) == 2) {
        int n = scan_workers(main_tid, arg.caller_tid, base, n_base, cur, MAX_WORKERS);
        if (n >= best_n) {
            best_n = n;
            memcpy(best, cur, (size_t)n * sizeof cur[0]);
        }
        if (n >= arg.want_workers && ++full_scans >= 3) {
            atomic_store(&arg.sampled, 1);
            break;
        }
        struct timespec ts = {0, 1000000};
        nanosleep(&ts, NULL);
    }

    pthread_join(th, NULL);
    if (arg.setprio_err) {
        fprintf(stderr, "setpriority(%d) failed: %s\n", target_nice, strerror(arg.setprio_err));
        return -1;
    }
    *caller_nice_out = arg.caller_nice;
    *n_workers_out = best_n;
    memcpy(workers_out, best, (size_t)best_n * sizeof best[0]);
    return 0;
}

static void fmt_nices(const WorkerInfo *w, int n, char *buf, size_t len) {
    size_t pos = 0;
    buf[0] = '\0';
    for (int i = 0; i < n && pos + 8 < len; i++) {
        pos += (size_t)snprintf(buf + pos, len - pos, "%s%d", i ? "," : "", w[i].nice_val);
    }
    if (n == 0) snprintf(buf, len, "(none)");
}

static int same_tids(const WorkerInfo *a, int na, const WorkerInfo *b, int nb) {
    if (na != nb || na == 0) return 0;
    for (int i = 0; i < na; i++) if (a[i].tid != b[i].tid) return 0;
    return 1;
}

static int all_match(const WorkerInfo *w, int n, int expected) {
    if (n == 0) return 0;
    for (int i = 0; i < n; i++) if (w[i].nice_val != expected) return 0;
    return 1;
}

int main(int argc, char **argv) {
    if (argc < 4) {
        fprintf(stderr, "usage: %s <puretd asset dir> <first_nice> <second_nice> [threads]\n", argv[0]);
        return 2;
    }
    const char *dir = argv[1];
    int first_nice = atoi(argv[2]);
    int second_nice = atoi(argv[3]);
    int threads = argc >= 5 ? atoi(argv[4]) : 4;
    if (threads < 2) threads = 2;
    if (threads > MAX_WORKERS) threads = MAX_WORKERS;

    char path[512], err[256];
    snprintf(path, sizeof path, "%s/prob5_wide.ptw", dir);
    ptd_net *p5 = ptd_net_load(path, err, sizeof err);
    if (!p5) { fprintf(stderr, "load failed: %s\n", err); return 2; }

    /* Collect 24 legal post-move positions from the opening board so 2-ply evaluation exercises all workers. */
    BoardState root;
    board_init(&root);
    static Play plays[MAX_PLAYS];
    BoardState posts[24];
    int n_posts = 0;
    static const int dice[3][2] = {{3, 1}, {4, 2}, {6, 5}};
    for (int d = 0; d < 3 && n_posts < 24; d++) {
        int k = get_legal_plays(&root, dice[d][0], dice[d][1], plays, MAX_PLAYS);
        for (int i = 0; i < k && n_posts < 24; i++) posts[n_posts++] = plays[i].resulting_state;
    }

    ptd_engine e = {.cubeless = p5, .threads = threads};

    int nice_a = 0, nice_b = 0, nw_a = 0, nw_b = 0;
    WorkerInfo wa[MAX_WORKERS], wb[MAX_WORKERS];

    if (run_job(&e, posts, n_posts, first_nice, &nice_a, wa, &nw_a) != 0) return 1;
    if (run_job(&e, posts, n_posts, second_nice, &nice_b, wb, &nw_b) != 0) return 1;

    const char *env_pool = getenv("PTDF_POOL");
    int pool_on = env_pool ? atoi(env_pool) != 0 : 1;

    char na_str[128], nb_str[128], order_str[32];
    fmt_nices(wa, nw_a, na_str, sizeof na_str);
    fmt_nices(wb, nw_b, nb_str, sizeof nb_str);
    snprintf(order_str, sizeof order_str, "%d -> %d", first_nice, second_nice);

    const char *reused = same_tids(wa, nw_a, wb, nw_b) ? "yes" : "no";
    int ok = all_match(wa, nw_a, nice_a) && all_match(wb, nw_b, nice_b);
    const char *verdict = ok ? "OK" : "MISMATCH";

    printf("%-11s | %-8s | %6d | %-11s | %6d | %-11s | %-6s | %s\n",
           pool_on ? "PTDF_POOL=1" : "PTDF_POOL=0",
           order_str, nice_a, na_str, nice_b, nb_str, reused, verdict);

    ptd_net_free(p5);
    return ok ? 0 : 1;
}
