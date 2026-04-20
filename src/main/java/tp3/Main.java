package tp3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Main {
    enum Algorithm { FCFS, ROUND_ROBIN, MIN_MIN }

    record Task(int id, int start, int end, double submissionTime) {
        int size() { return end - start + 1; }
    }

    static class Resource {
        final int id;
        final double mips;
        double availableAt = 0.0;
        double busyTime = 0.0;

        Resource(int id, double mips) {
            this.id = id;
            this.mips = mips;
        }
    }

    record ResultRow(int taskId, int resourceId, double submit, double start, double finish, int primeCount) {}

    record Metrics(double makespan, double avgWaiting, double utilization) {}

    public static void main(String[] args) {
        int upper = 100_000;
        int taskCount = 20;
        List<Resource> baseResources = List.of(
                new Resource(0, 1100),
                new Resource(1, 1000),
                new Resource(2, 900),
                new Resource(3, 1200),
                new Resource(4, 950)
        );
        List<Task> tasks = createTasks(upper, taskCount);

        for (Algorithm algorithm : Algorithm.values()) {
            List<Resource> resources = cloneResources(baseResources);
            List<ResultRow> rows = simulate(tasks, resources, algorithm);
            Metrics metrics = metrics(rows, resources);
            printSummary(algorithm, metrics);
        }
    }

    static List<Task> createTasks(int upper, int taskCount) {
        List<Task> tasks = new ArrayList<>();
        int chunk = upper / taskCount;
        int start = 1;
        for (int i = 0; i < taskCount; i++) {
            int end = (i == taskCount - 1) ? upper : start + chunk - 1;
            tasks.add(new Task(i, start, end, 0));
            start = end + 1;
        }
        return tasks;
    }

    static List<Resource> cloneResources(List<Resource> resources) {
        List<Resource> out = new ArrayList<>();
        for (Resource r : resources) out.add(new Resource(r.id, r.mips));
        return out;
    }

    static List<ResultRow> simulate(List<Task> tasks, List<Resource> resources, Algorithm algorithm) {
        return switch (algorithm) {
            case FCFS -> runFcfs(tasks, resources);
            case ROUND_ROBIN -> runRoundRobin(tasks, resources);
            case MIN_MIN -> runMinMin(tasks, resources);
        };
    }

    static List<ResultRow> runFcfs(List<Task> tasks, List<Resource> resources) {
        List<ResultRow> rows = new ArrayList<>();
        for (Task t : tasks) {
            Resource r = resources.stream().min(Comparator.comparingDouble(x -> x.availableAt)).orElseThrow();
            rows.add(execute(t, r));
        }
        return rows;
    }

    static List<ResultRow> runRoundRobin(List<Task> tasks, List<Resource> resources) {
        List<ResultRow> rows = new ArrayList<>();
        int idx = 0;
        for (Task t : tasks) {
            Resource r = resources.get(idx);
            rows.add(execute(t, r));
            idx = (idx + 1) % resources.size();
        }
        return rows;
    }

    static List<ResultRow> runMinMin(List<Task> tasks, List<Resource> resources) {
        List<ResultRow> rows = new ArrayList<>();
        List<Task> pending = new ArrayList<>(tasks);
        while (!pending.isEmpty()) {
            Task bestTask = null;
            Resource bestResource = null;
            double bestFinish = Double.MAX_VALUE;
            for (Task t : pending) {
                for (Resource r : resources) {
                    double start = Math.max(t.submissionTime, r.availableAt);
                    double finish = start + estimateDuration(t, r);
                    if (finish < bestFinish) {
                        bestFinish = finish;
                        bestTask = t;
                        bestResource = r;
                    }
                }
            }
            rows.add(execute(bestTask, bestResource));
            pending.remove(bestTask);
        }
        return rows;
    }

    static ResultRow execute(Task task, Resource resource) {
        double start = Math.max(task.submissionTime, resource.availableAt);
        int primeCount = computePrimes(task.start, task.end).size();
        double duration = estimateDuration(task, resource);
        double finish = start + duration;
        resource.availableAt = finish;
        resource.busyTime += duration;
        return new ResultRow(task.id, resource.id, task.submissionTime, start, finish, primeCount);
    }

    static double estimateDuration(Task task, Resource resource) {
        return (task.size() * 160.0) / resource.mips;
    }

    static Metrics metrics(List<ResultRow> rows, List<Resource> resources) {
        double minStart = rows.stream().mapToDouble(ResultRow::start).min().orElse(0);
        double maxFinish = rows.stream().mapToDouble(ResultRow::finish).max().orElse(0);
        double makespan = maxFinish - minStart;
        double avgWait = rows.stream().mapToDouble(r -> r.start - r.submit).average().orElse(0);

        double totalWindow = maxFinish;
        double avgUtil = resources.stream()
                .mapToDouble(r -> totalWindow == 0 ? 0 : r.busyTime / totalWindow)
                .average()
                .orElse(0);
        return new Metrics(makespan, avgWait, avgUtil);
    }

    static void printSummary(Algorithm algorithm, Metrics m) {
        System.out.printf("%-12s makespan=%8.2f  avg_wait=%8.2f  utilization=%6.2f%%%n",
                algorithm, m.makespan, m.avgWaiting, m.utilization * 100);
    }

    static boolean isPrime(int n) {
        if (n <= 1) return false;
        if (n == 2) return true;
        if (n % 2 == 0) return false;
        for (int i = 3; i * i <= n; i += 2) {
            if (n % i == 0) return false;
        }
        return true;
    }

    static List<Integer> computePrimes(int start, int end) {
        List<Integer> primes = new ArrayList<>();
        for (int i = start; i <= end; i++) {
            if (isPrime(i)) primes.add(i);
        }
        return primes;
    }
}
