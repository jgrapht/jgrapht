/*
 * (C) Copyright 2019-2026, by Semen Chudakov and Contributors.
 *
 * JGraphT : a free Java graph-theory library
 *
 * See the CONTRIBUTORS.md file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0, or the
 * GNU Lesser General Public License v2.1 or later
 * which is available at
 * http://www.gnu.org/licenses/old-licenses/lgpl-2.1-standalone.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR LGPL-2.1-or-later
 */
package org.jgrapht.alg.shortestpath;

import org.jgrapht.*;
import org.jgrapht.generate.*;
import org.jgrapht.graph.*;
import org.jgrapht.util.*;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the {@link YenKShortestPath}.
 */
public class YenKShortestPathTest extends BaseKShortestPathTest
{
    /**
     * Seed value which is used to generate random graphs by
     * {@code getRandomGraph(Graph, int, double)} method.
     */
    private static final long SEED = 13l;

    @Test
    public void testNegativeK()
    {
        assertThrows(IllegalArgumentException.class, () -> {
            Graph<Integer, DefaultWeightedEdge> graph =
                new SimpleDirectedWeightedGraph<>(DefaultWeightedEdge.class);
            Graphs.addEdgeWithVertices(graph, 1, 2);
            new YenKShortestPath<>(graph).getPaths(1, 2, -1);
        });
    }

    /**
     * If k equals to $0$ and there is no paths in the graph between source and target, no exception
     * should be thrown and an empty list should be returned.
     */
    @Test
    public void testKEqualsZero()
    {
        Graph<Integer, DefaultWeightedEdge> graph =
            new SimpleDirectedWeightedGraph<>(DefaultWeightedEdge.class);
        graph.addVertex(1);
        graph.addVertex(2);
        List<GraphPath<Integer, DefaultWeightedEdge>> paths =
            new YenKShortestPath<>(graph).getPaths(1, 2, 0);
        assertEquals(0, paths.size());
    }

    @Test
    public void testNoSourceGraph()
    {
        assertThrows(IllegalArgumentException.class, () -> {
            Graph<Integer, DefaultWeightedEdge> graph =
                new SimpleDirectedWeightedGraph<>(DefaultWeightedEdge.class);
            graph.addVertex(2);
            new YenKShortestPath<>(graph).getPaths(1, 2, 1);
        });

    }

    @Test
    public void testNoSinkGraph()
    {
        assertThrows(IllegalArgumentException.class, () -> {
            Graph<Integer, DefaultWeightedEdge> graph =
                new SimpleDirectedWeightedGraph<>(DefaultWeightedEdge.class);
            graph.addVertex(1);
            new YenKShortestPath<>(graph).getPaths(1, 2, 1);
        });
    }

    @Test
    public void testCyclicGraph()
    {
        Graph<Integer, DefaultWeightedEdge> graph =
            new SimpleDirectedWeightedGraph<>(DefaultWeightedEdge.class);
        readGraph(graph, cyclicGraph3);
        List<GraphPath<Integer, DefaultWeightedEdge>> paths =
            new YenKShortestPath<>(graph).getPaths(1, 3, 1);
        List<Double> weights = Collections.singletonList(2.0);

        assertSameWeights(paths, weights);
    }

    /**
     * If the specified k is greater than the total amount of paths between source and target, a
     * list of all existing paths should be returned and no exception should be thrown.
     */
    @Test
    public void testLessThanKPaths()
    {
        Graph<Integer, DefaultWeightedEdge> graph =
            new SimpleDirectedWeightedGraph<>(DefaultWeightedEdge.class);
        readGraph(graph, simpleGraph1);
        List<GraphPath<Integer, DefaultWeightedEdge>> paths =
            new YenKShortestPath<>(graph).getPaths(1, 12, 12);
        List<Double> weights =
            Arrays.asList(55.0, 58.0, 59.0, 61.0, 62.0, 64.0, 65.0, 68.0, 68.0, 71.0);

        assertSameWeights(paths, weights);
    }

    @Test
    public void testOnRandomGraphs()
    {
        Random random = new Random(SEED);
        int n = 25;
        double p = 0.1;
        int numberOfRandomEdges = 5;
        for (int i = 0; i < 50; i++) {
            DirectedWeightedPseudograph<Integer, DefaultWeightedEdge> graph =
                new DirectedWeightedPseudograph<>(DefaultWeightedEdge.class);
            graph.setVertexSupplier(SupplierUtil.createIntegerSupplier());
            getRandomGraph(graph, n, p, random);
            Integer source = (int) (random.nextDouble() * n);
            Integer target = (int) (random.nextDouble() * n);
            Set<DefaultWeightedEdge> randomEdges = getRandomEdges(graph, numberOfRandomEdges);
            PathValidator<Integer, DefaultWeightedEdge> pathValidator =
                (path, edge) -> !randomEdges.contains(edge);
            testOnRandomGraph(graph, source, target, pathValidator);
        }
    }

    /**
     * Computes all simple shortest paths between {@code source} and {@code target} without
     * {@code pathValidator}. Then computes all shortest paths between {@code source} and
     * {@code target} with {@code pathValidator}. Finally, checks that only valid paths are returned
     * using {@code isValidPath}.
     *
     *
     * @param graph graph the iterator is being tested on
     * @param source source vertex
     * @param target target vertex
     * @param pathValidator validator for returned paths paths
     */
    private void testOnRandomGraph(
        Graph<Integer, DefaultWeightedEdge> graph, Integer source, Integer target,
        PathValidator<Integer, DefaultWeightedEdge> pathValidator)
    {
        int maximumNumberOfPaths = Integer.MAX_VALUE; // iterate all paths

        List<GraphPath<Integer, DefaultWeightedEdge>> paths =
            new YenKShortestPath<>(graph).getPaths(source, target, maximumNumberOfPaths);
        List<GraphPath<Integer, DefaultWeightedEdge>> validatedPaths =
            new YenKShortestPath<>(graph, pathValidator)
                .getPaths(source, target, maximumNumberOfPaths);

        Set<GraphPath<Integer, DefaultWeightedEdge>> uniquePaths = new HashSet<>();

        int pathsIndex = 0;
        int validatedPathsIndex = 0;
        while (pathsIndex < paths.size() || validatedPathsIndex < validatedPaths.size()) {
            GraphPath<Integer, DefaultWeightedEdge> path = paths.get(pathsIndex);
            if (!isValidPath(path, pathValidator)) {
                ++pathsIndex;
            } else {
                GraphPath<Integer, DefaultWeightedEdge> validatedPath =
                    validatedPaths.get(validatedPathsIndex);

                assertEquals(validatedPath, path);
                ((GraphWalk<Integer, DefaultWeightedEdge>) validatedPath).verify();

                uniquePaths.add(validatedPath);

                ++pathsIndex;
                ++validatedPathsIndex;
            }
        }

        assertEquals(validatedPaths.size(), uniquePaths.size());
    }

    /**
     * Checks that {@code path} is valid w.r.t. the {@code pathValidator}. For the original path
     * $source = v_1, ... ,v_n = target$ for every pair of consecutive intermediate vertices $v_i,
     * v_{i+1}$ checks that the edge $(v_i, v_{i+1})$ can be added to the subpath $v1, ..., v_i$.
     *
     * @param path path to be checked for correctness
     * @param pathValidator validator
     * @return {@code true} iff {@code path} is correct w.r.t. {@code pathValidator}
     */
    private boolean isValidPath(
        GraphPath<Integer, DefaultWeightedEdge> path,
        PathValidator<Integer, DefaultWeightedEdge> pathValidator)
    {
        Graph<Integer, DefaultWeightedEdge> graph = path.getGraph();
        List<Integer> vertices = path.getVertexList();
        List<DefaultWeightedEdge> edges = path.getEdgeList();

        int startVertex = vertices.get(0);
        double weight = 0.0;

        for (int i = 0; i < vertices.size() - 1; ++i) {
            int endVertex = vertices.get(i);
            DefaultWeightedEdge edge = edges.get(i);

            List<Integer> verticesSublist = vertices.subList(0, i + 1);
            List<DefaultWeightedEdge> edgesSublist = edges.subList(0, i);

            GraphPath<Integer, DefaultWeightedEdge> subpath = new GraphWalk<>(
                graph, startVertex, endVertex, verticesSublist, edgesSublist, weight);

            if (!pathValidator.isValidPath(subpath, edge)) {
                return false;
            }

            weight += graph.getEdgeWeight(edge);
        }

        return true;
    }

    /**
     * Generates random graph from the $G(n, p)$ model.
     *
     * @param graph graph instance for the generator
     * @param n the number of nodes
     * @param p the edge probability
     */
    private void getRandomGraph(
        Graph<Integer, DefaultWeightedEdge> graph, int n, double p, Random random)
    {
        GnpRandomGraphGenerator<Integer, DefaultWeightedEdge> generator =
            new GnpRandomGraphGenerator<>(n, p, random, false);
        generator.generateGraph(graph);

        graph.edgeSet().forEach(e -> graph.setEdgeWeight(e, random.nextDouble()));
    }

    /**
     * Computes a set of random vertices of {@code graph}. The size of the set is
     * {@code numberOfEdges}.
     *
     * @param graph a graph
     * @param numberOfEdges number of random vertices
     * @return set of random vertices
     */
    private Set<DefaultWeightedEdge> getRandomEdges(
        Graph<Integer, DefaultWeightedEdge> graph, int numberOfEdges)
    {
        Set<DefaultWeightedEdge> result = CollectionUtil.newHashSetWithExpectedSize(numberOfEdges);
        Object[] edges = graph.edgeSet().toArray();
        Random random = new Random(SEED);
        while (result.size() != numberOfEdges) {
            result.add((DefaultWeightedEdge) edges[random.nextInt(edges.length)]);
        }
        return result;
    }

    /**
     * Checks that {@code paths} has weights identical to {@code weights} in the same order.
     *
     * @param paths graph paths
     * @param weights expected weights
     */
    private void assertSameWeights(
        List<GraphPath<Integer, DefaultWeightedEdge>> paths, List<Double> weights)
    {
        assertEquals(weights.size(), paths.size());
        for (int i = 0; i < paths.size(); i++) {
            assertEquals(weights.get(i), paths.get(i).getWeight(), 1e-9);
        }
    }

    /**
     * Paths which visit the same vertices through different parallel edges are distinct. Here the
     * two parallel edges $1 - 0$ form two different roots for the deviations at vertex $0$, so
     * the edge which the first root masks must not be masked for the second one.
     */
    @Test
    public void testParallelEdgesInRootPath()
    {
        Graph<Integer, DefaultWeightedEdge> graph =
            new WeightedMultigraph<>(DefaultWeightedEdge.class);
        Graphs.addAllVertices(graph, Arrays.asList(0, 1, 2));
        Graphs.addEdge(graph, 1, 0, 1.0);
        Graphs.addEdge(graph, 1, 0, 1.0);
        Graphs.addEdge(graph, 0, 2, 1.0);
        Graphs.addEdge(graph, 0, 2, 1.0);
        Graphs.addEdge(graph, 0, 2, 1.0);
        Graphs.addEdge(graph, 1, 2, 1.0);

        List<GraphPath<Integer, DefaultWeightedEdge>> paths =
            new YenKShortestPath<>(graph).getPaths(1, 2, 22);

        assertEquals(7, paths.size());
        assertIsPrefixOfAllSimplePaths(graph, 1, 2, paths);
    }

    /**
     * Compares the algorithm with a brute-force enumeration of all simple paths on small random
     * directed and undirected multigraphs and pseudographs. Small integer weights are used to
     * produce a lot of paths of equal weight.
     */
    @Test
    public void testRandomMultigraphsAgainstBruteForce()
    {
        Random random = new Random(SEED);
        for (int i = 0; i < 2000; i++) {
            Graph<Integer, DefaultWeightedEdge> graph = getRandomMultigraph(random, i % 4);
            int source = 0;
            int sink = graph.vertexSet().size() - 1;
            int numberOfPaths = getAllSimplePathWeights(graph, source, sink).size();
            int k = random.nextBoolean() ? numberOfPaths + 1 : random.nextInt(numberOfPaths + 1);

            List<GraphPath<Integer, DefaultWeightedEdge>> paths =
                new YenKShortestPath<>(graph).getPaths(source, sink, k);

            assertEquals(Math.min(k, numberOfPaths), paths.size(), "graph " + i + ": " + graph);
            assertIsPrefixOfAllSimplePaths(graph, source, sink, paths);
        }
    }

    /**
     * Generates a small random graph which can contain parallel edges.
     *
     * @param random random numbers generator
     * @param type $0$ - directed multigraph, $1$ - undirected multigraph, $2$ - directed
     *        pseudograph, $3$ - undirected pseudograph
     * @return generated graph
     */
    private static Graph<Integer, DefaultWeightedEdge> getRandomMultigraph(Random random, int type)
    {
        Graph<Integer, DefaultWeightedEdge> graph;
        switch (type) {
        case 0:
            graph = new DirectedWeightedMultigraph<>(DefaultWeightedEdge.class);
            break;
        case 1:
            graph = new WeightedMultigraph<>(DefaultWeightedEdge.class);
            break;
        case 2:
            graph = new DirectedWeightedPseudograph<>(DefaultWeightedEdge.class);
            break;
        default:
            graph = new WeightedPseudograph<>(DefaultWeightedEdge.class);
            break;
        }
        int numberOfVertices = 2 + random.nextInt(6);
        for (int i = 0; i < numberOfVertices; i++) {
            graph.addVertex(i);
        }
        int numberOfEdges = random.nextInt(19);
        for (int i = 0; i < numberOfEdges; i++) {
            int u = random.nextInt(numberOfVertices);
            int v = random.nextInt(numberOfVertices);
            if (u != v || graph.getType().isAllowingSelfLoops()) {
                Graphs.addEdge(graph, u, v, random.nextInt(3));
            }
        }
        return graph;
    }

    /**
     * Checks that {@code paths} are distinct simple paths between {@code source} and {@code sink}
     * and that their weights are the smallest weights among all such paths in non-decreasing
     * order. Paths are identified by their edges.
     *
     * @param graph graph
     * @param source source vertex
     * @param sink sink vertex
     * @param paths paths to check
     */
    private static void assertIsPrefixOfAllSimplePaths(
        Graph<Integer, DefaultWeightedEdge> graph, int source, int sink,
        List<GraphPath<Integer, DefaultWeightedEdge>> paths)
    {
        List<Double> expectedWeights = getAllSimplePathWeights(graph, source, sink);
        Set<List<DefaultWeightedEdge>> edgeLists = new HashSet<>();
        for (int i = 0; i < paths.size(); i++) {
            GraphPath<Integer, DefaultWeightedEdge> path = paths.get(i);
            String message = "path " + i + " in " + graph;
            assertEquals(expectedWeights.get(i), path.getWeight(), 1e-9, message);
            assertEquals(
                path.getVertexList().size(), new HashSet<>(path.getVertexList()).size(), message);
            edgeLists.add(path.getEdgeList());
        }
        assertEquals(paths.size(), edgeLists.size(), "duplicate paths in " + graph);
    }

    /**
     * Enumerates all simple paths between {@code source} and {@code sink} using a depth-first
     * search over the edges of the {@code graph}.
     *
     * @param graph graph
     * @param source source vertex
     * @param sink sink vertex
     * @return sorted weights of all simple paths
     */
    private static List<Double> getAllSimplePathWeights(
        Graph<Integer, DefaultWeightedEdge> graph, int source, int sink)
    {
        List<Double> weights = new ArrayList<>();
        Set<Integer> visited = new HashSet<>();
        visited.add(source);
        collectSimplePathWeights(graph, source, sink, 0.0, visited, weights);
        Collections.sort(weights);
        return weights;
    }

    private static void collectSimplePathWeights(
        Graph<Integer, DefaultWeightedEdge> graph, int vertex, int sink, double weight,
        Set<Integer> visited, List<Double> weights)
    {
        if (vertex == sink) {
            weights.add(weight);
            return;
        }
        for (DefaultWeightedEdge edge : graph.outgoingEdgesOf(vertex)) {
            Integer next = Graphs.getOppositeVertex(graph, edge, vertex);
            if (visited.add(next)) {
                collectSimplePathWeights(
                    graph, next, sink, weight + graph.getEdgeWeight(edge), visited, weights);
                visited.remove(next);
            }
        }
    }
}
