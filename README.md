# Prime Grid Simulation (Minimal)

## Requirements
- Java 17+
- Maven 3.9+

## Build
```bash
mvn -q clean package
```

If Maven cannot download dependencies in your environment, use:
```bash
javac src/main/java/tp3/Main.java
```

## Run
With Maven:
```bash
mvn -q compile exec:java -Dexec.mainClass=tp3.Main
```

Without Maven:
```bash
java -cp src/main/java tp3.Main
```

## Included schedulers
- FCFS
- ROUND_ROBIN
- MIN_MIN

## Output metrics
- makespan
- average waiting time
- average resource utilization
