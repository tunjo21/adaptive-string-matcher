# Adaptive String-Matching Algorithm Router

A Java-based algorithm selection system that dynamically chooses between multiple string-matching algorithms based on input characteristics, computational complexity and resource constraints.

## Overview

String matching is a fundamental problem in computer science, but different algorithms perform differently depending on the input.

This project explores the design of an adaptive routing system that evaluates workload characteristics and selects an appropriate string-matching algorithm while operating within CPU and memory budgets.

Rather than relying on a single implementation, the router considers the trade-offs between preprocessing costs, matching performance and memory consumption to make efficient algorithm-selection decisions.

## Key Features

- **Adaptive Algorithm Selection:** Routes workloads to the most suitable algorithm based on input characteristics.
- **Performance Analysis:** Considers preprocessing and matching costs when evaluating algorithm suitability.
- **Resource-Aware Execution:** Operates within defined CPU and memory constraints.
- **Algorithm Comparison:** Evaluates five different string-matching approaches.
- **Automated Testing:** Uses JUnit to validate correctness and resource compliance.

## Algorithms

The system integrates five string-matching algorithms:

- Algorithm A
- Algorithm B
- Algorithm C
- Algorithm D
- Algorithm E

Each algorithm has different time and space complexity characteristics, creating different performance trade-offs across workloads.

## Technical Stack

- Java 21
- Docker
- JUnit 5
- Algorithm Analysis
- Data Structures and Complexity Analysis

## Project Structure

```text
src/
├── Router.java
├── StringMatching.java
├── Matchers.java
├── Workload.java
└── Budget.java

test/
└── TestAss2.java
```

## Performance Considerations

The routing strategy considers several factors:

- Text length
- Number of patterns
- Pattern lengths
- Alphabet characteristics
- Preprocessing overhead
- CPU execution time
- Memory allocation

The objective is to select an algorithm that satisfies the available resource budgets while maintaining correct matching results.

## Running the Project

### Build the Docker image

```bash
docker build -f src/Dockerfile.alpine -t string-matching-router .
```

### Execute the test suite

```bash
docker run --rm --cpus=1 --memory=2g -v "$PWD":/work string-matching-router
```

## Key Learning Areas

- Algorithm design and analysis
- Time and space complexity
- Performance optimisation
- Resource-aware computing
- Algorithm selection and engineering trade-offs
- Java development and automated testing

---

*Exploring the intersection of algorithm theory, software engineering and performance optimisation.*
