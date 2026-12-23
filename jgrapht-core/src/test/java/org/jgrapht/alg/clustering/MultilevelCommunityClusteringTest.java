/*
 * (C) Copyright 2025-2026, by Xiangyu Mao, Hanine Gharsalli and Contributors.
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
package org.jgrapht.alg.clustering;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

import org.jgrapht.Graph;
import org.jgrapht.alg.clustering.LeidenClustering.Quality;
import org.jgrapht.alg.interfaces.ClusteringAlgorithm;
import org.jgrapht.alg.connectivity.ConnectivityInspector;
import org.jgrapht.generate.GnpRandomGraphGenerator;
import org.jgrapht.generate.NamedGraphGenerator;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DefaultUndirectedGraph;
import org.jgrapht.graph.DefaultUndirectedWeightedGraph;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.Pseudograph;
import org.jgrapht.graph.builder.GraphTypeBuilder;
import org.jgrapht.util.SupplierUtil;
import org.junit.jupiter.api.Test;

/**
 * Tests which check properties shared by {@link LouvainClustering} and {@link LeidenClustering}.
 */
public class MultilevelCommunityClusteringTest
{
    private static final int[] SEEDS = { 1, 2, 3, 5, 8, 13, 21, 34, 55, 89 };

    private static <V, E> double modularity(Graph<V, E> g, List<Set<V>> clusters)
    {
        return new UndirectedModularityMeasurer<>(g).modularity(clusters);
    }

    /** Two triangles joined by a single edge. */
    private static Graph<Integer, DefaultEdge> twoTriangles()
    {
        Graph<Integer, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (int i = 0; i < 6; i++) {
            g.addVertex(i);
        }
        g.addEdge(0, 1);
        g.addEdge(1, 2);
        g.addEdge(0, 2);
        g.addEdge(3, 4);
        g.addEdge(4, 5);
        g.addEdge(3, 5);
        g.addEdge(2, 3);
        return g;
    }

    /** Two cliques of size four joined by a single edge. */
    private static Graph<Integer, DefaultEdge> twoCliques()
    {
        Graph<Integer, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (int i = 0; i < 8; i++) {
            g.addVertex(i);
        }
        for (int base = 0; base < 8; base += 4) {
            for (int i = 0; i < 4; i++) {
                for (int j = i + 1; j < 4; j++) {
                    g.addEdge(base + i, base + j);
                }
            }
        }
        g.addEdge(3, 4);
        return g;
    }

    /** A ring of cliques, each connected to the next by a single edge. */
    private static Graph<Integer, DefaultEdge> ringOfCliques(int cliques, int size)
    {
        Graph<Integer, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (int i = 0; i < cliques * size; i++) {
            g.addVertex(i);
        }
        for (int c = 0; c < cliques; c++) {
            for (int i = 0; i < size; i++) {
                for (int j = i + 1; j < size; j++) {
                    g.addEdge(c * size + i, c * size + j);
                }
            }
            g.addEdge(c * size + size - 1, ((c + 1) % cliques) * size);
        }
        return g;
    }

    private static Graph<Integer, DefaultEdge> karateClub()
    {
        Graph<Integer, DefaultEdge> g =
            GraphTypeBuilder.undirected().vertexSupplier(SupplierUtil.createIntegerSupplier())
                .edgeSupplier(SupplierUtil.createDefaultEdgeSupplier()).buildGraph();
        new NamedGraphGenerator<Integer, DefaultEdge>().generateZacharyKarateClubGraph(g);
        return g;
    }

    private static void assertPartition(Graph<Integer, ?> g, List<Set<Integer>> clusters)
    {
        Set<Integer> seen = new HashSet<>();
        for (Set<Integer> c : clusters) {
            assertTrue(!c.isEmpty(), "empty cluster");
            for (Integer v : c) {
                assertTrue(seen.add(v), "vertex in more than one cluster: " + v);
            }
        }
        assertEquals(g.vertexSet(), seen);
    }

    private static <E> void assertConnectedClusters(Graph<Integer, E> g, List<Set<Integer>> cs)
    {
        for (Set<Integer> c : cs) {
            assertTrue(
                new ConnectivityInspector<>(new org.jgrapht.graph.AsSubgraph<>(g, c))
                    .isConnected(),
                "disconnected cluster " + c);
        }
    }

    private static final List<Function<Graph<Integer, DefaultEdge>, ClusteringAlgorithm<Integer>>> ALGORITHMS =
        List.of(
            g -> new LouvainClustering<>(g, 1.0, new Random(42)),
            g -> new LeidenClustering<>(g, 1.0, new Random(42), Quality.MODULARITY));

    @Test
    public void testModularityOfTwoTriangles()
    {
        Graph<Integer, DefaultEdge> g = twoTriangles();
        for (var factory : ALGORITHMS) {
            List<Set<Integer>> clusters = factory.apply(g).getClustering().getClusters();
            assertEquals(2, clusters.size());
            assertEquals(Set.of(0, 1, 2), clusters.stream().filter(c -> c.contains(0)).findFirst().get());
            assertEquals(Set.of(3, 4, 5), clusters.stream().filter(c -> c.contains(3)).findFirst().get());
            // 2 * (3/7 - (7/14)^2)
            assertEquals(5.0 / 14.0, modularity(g, clusters), 1e-12);
        }
    }

    @Test
    public void testRingOfCliques()
    {
        Graph<Integer, DefaultEdge> g = ringOfCliques(10, 5);
        for (int seed : SEEDS) {
            for (ClusteringAlgorithm<Integer> alg : List.of(
                new LouvainClustering<>(g, 1.0, new Random(seed)),
                new LeidenClustering<>(g, 1.0, new Random(seed), Quality.MODULARITY)))
            {
                List<Set<Integer>> clusters = alg.getClustering().getClusters();
                assertPartition(g, clusters);
                // the optimal modularity partition is a clique per community, or pairs of
                // adjacent cliques; both have at least this modularity
                assertTrue(modularity(g, clusters) > 0.8, "seed " + seed);
            }
        }
    }

    @Test
    public void testKarateClubModularityLeiden()
    {
        Graph<Integer, DefaultEdge> g = karateClub();
        assertEquals(34, g.vertexSet().size());
        for (int seed : SEEDS) {
            List<Set<Integer>> clusters =
                new LeidenClustering<>(g, 1.0, new Random(seed), Quality.MODULARITY)
                    .getClustering().getClusters();
            assertPartition(g, clusters);
            // 0.4198 is the optimal modularity of the karate club
            assertEquals(0.4198, modularity(g, clusters), 1e-4, "seed " + seed);
        }
    }

    @Test
    public void testKarateClubModularityLouvain()
    {
        Graph<Integer, DefaultEdge> g = karateClub();
        double best = 0;
        for (int seed : SEEDS) {
            List<Set<Integer>> clusters =
                new LouvainClustering<>(g, 1.0, new Random(seed)).getClustering().getClusters();
            assertPartition(g, clusters);
            double q = modularity(g, clusters);
            // a single Louvain run may end in a local optimum
            assertTrue(q > 0.38, "seed " + seed + " modularity " + q);
            assertTrue(q < 0.4199, "seed " + seed + " modularity " + q);
            best = Math.max(best, q);
        }
        assertTrue(best > 0.41, "best modularity " + best);
    }

    @Test
    public void testLeidenCommunitiesAreConnectedOnRandomGraphs()
    {
        for (int seed : SEEDS) {
            for (double p : new double[] { 0.02, 0.05, 0.1 }) {
                Graph<Integer, DefaultEdge> g =
                    GraphTypeBuilder.undirected().vertexSupplier(SupplierUtil.createIntegerSupplier())
                        .edgeSupplier(SupplierUtil.createDefaultEdgeSupplier()).buildGraph();
                new GnpRandomGraphGenerator<Integer, DefaultEdge>(150, p, seed).generateGraph(g);
                for (Quality quality : Quality.values()) {
                    double resolution = quality == Quality.CPM ? 0.1 : 1.0;
                    List<Set<Integer>> clusters = new LeidenClustering<>(
                        g, resolution, new Random(seed), quality).getClustering().getClusters();
                    assertPartition(g, clusters);
                    assertConnectedClusters(g, clusters);
                }
            }
        }
    }

    @Test
    public void testLeidenIsAtLeastAsGoodAsGreedyModularityOnKarateClub()
    {
        Graph<Integer, DefaultEdge> g = karateClub();
        double greedy = modularity(g, new GreedyModularityAlgorithm<>(g).getClustering().getClusters());
        double leiden = modularity(g, new LeidenClustering<>(g, 1.0, new Random(7), Quality.MODULARITY)
            .getClustering().getClusters());
        assertTrue(leiden >= greedy - 1e-9, leiden + " < " + greedy);
    }

    @Test
    public void testSelfLoopsDoNotChangeStructure()
    {
        Graph<Integer, DefaultEdge> g = new Pseudograph<>(DefaultEdge.class);
        Graph<Integer, DefaultEdge> base = twoCliques();
        base.vertexSet().forEach(g::addVertex);
        base.edgeSet().forEach(e -> g.addEdge(base.getEdgeSource(e), base.getEdgeTarget(e)));
        for (int v : g.vertexSet()) {
            g.addEdge(v, v);
            g.addEdge(v, v);
        }
        for (int seed : SEEDS) {
            for (ClusteringAlgorithm<Integer> alg : List.of(
                new LouvainClustering<>(g, 1.0, new Random(seed)),
                new LeidenClustering<>(g, 1.0, new Random(seed), Quality.MODULARITY)))
            {
                List<Set<Integer>> clusters = alg.getClustering().getClusters();
                assertEquals(2, clusters.size(), "seed " + seed);
                for (Set<Integer> c : clusters) {
                    assertTrue(c.equals(Set.of(0, 1, 2, 3)) || c.equals(Set.of(4, 5, 6, 7)));
                }
            }
        }
    }

    @Test
    public void testMultipleEdgesAreSummed()
    {
        // a double edge must behave like a single edge of weight two
        Graph<Integer, DefaultEdge> multi = new Pseudograph<>(DefaultEdge.class);
        Graph<Integer, DefaultWeightedEdge> weighted =
            new DefaultUndirectedWeightedGraph<>(DefaultWeightedEdge.class);
        for (int i = 0; i < 6; i++) {
            multi.addVertex(i);
            weighted.addVertex(i);
        }
        int[][] edges = { { 0, 1 }, { 1, 2 }, { 0, 2 }, { 3, 4 }, { 4, 5 }, { 3, 5 } };
        for (int[] e : edges) {
            multi.addEdge(e[0], e[1]);
            multi.addEdge(e[0], e[1]);
            weighted.setEdgeWeight(weighted.addEdge(e[0], e[1]), 2.0);
        }
        multi.addEdge(2, 3);
        weighted.setEdgeWeight(weighted.addEdge(2, 3), 1.0);

        List<Set<Integer>> a =
            new LeidenClustering<>(multi, 1.0, new Random(3), Quality.MODULARITY)
                .getClustering().getClusters();
        List<Set<Integer>> b =
            new LeidenClustering<>(weighted, 1.0, new Random(3), Quality.MODULARITY)
                .getClustering().getClusters();
        assertEquals(new HashSet<>(a), new HashSet<>(b));
        assertEquals(2, a.size());
    }

    @Test
    public void testCpmRespectsDensityThreshold()
    {
        Graph<Integer, DefaultEdge> g = twoCliques();

        // cliques have density 1, the union has density 13/28
        List<Set<Integer>> separate = new LeidenClustering<>(g, 0.5, new Random(1), Quality.CPM)
            .getClustering().getClusters();
        assertEquals(2, separate.size());

        // very low threshold: everything is worth merging
        List<Set<Integer>> merged = new LeidenClustering<>(g, 0.01, new Random(1), Quality.CPM)
            .getClustering().getClusters();
        assertEquals(1, merged.size());

        // threshold above any possible density: singletons only
        List<Set<Integer>> singletons = new LeidenClustering<>(g, 2.0, new Random(1), Quality.CPM)
            .getClustering().getClusters();
        assertEquals(8, singletons.size());
    }

    @Test
    public void testCpmDoesNotDependOnDegree()
    {
        // A star with many leaves: under modularity the hub degree matters, under CPM a pair
        // joined by an edge has density 1 and is worth keeping together whatever the degrees are
        Graph<Integer, DefaultEdge> g = new DefaultUndirectedGraph<>(DefaultEdge.class);
        for (int i = 0; i < 12; i++) {
            g.addVertex(i);
        }
        g.addEdge(0, 1);
        for (int i = 2; i < 12; i++) {
            g.addEdge(0, i);
        }
        List<Set<Integer>> clusters = new LeidenClustering<>(g, 0.9, new Random(1), Quality.CPM)
            .getClustering().getClusters();
        assertPartition(g, clusters);
        // with density threshold 0.9 only one edge can form a community with the hub
        long pairs = clusters.stream().filter(c -> c.size() == 2).count();
        assertEquals(1, pairs);
        assertEquals(11, clusters.size());
    }

    @Test
    public void testZeroWeightEdgesDoNotConnect()
    {
        Graph<Integer, DefaultWeightedEdge> g =
            new DefaultUndirectedWeightedGraph<>(DefaultWeightedEdge.class);
        for (int i = 0; i < 4; i++) {
            g.addVertex(i);
        }
        g.setEdgeWeight(g.addEdge(0, 1), 1.0);
        g.setEdgeWeight(g.addEdge(2, 3), 1.0);
        g.setEdgeWeight(g.addEdge(1, 2), 0.0);
        for (int seed : SEEDS) {
            List<Set<Integer>> clusters =
                new LeidenClustering<>(g, 1.0, new Random(seed), Quality.MODULARITY)
                    .getClustering().getClusters();
            assertEquals(2, clusters.size());
        }
    }

    @Test
    public void testSameSeedGivesSameResult()
    {
        Graph<Integer, DefaultEdge> g = karateClub();
        assertEquals(
            new LeidenClustering<>(g, 1.0, new Random(99), Quality.MODULARITY).getClustering()
                .getClusters(),
            new LeidenClustering<>(g, 1.0, new Random(99), Quality.MODULARITY).getClustering()
                .getClusters());
        assertEquals(
            new LouvainClustering<>(g, 1.0, new Random(99)).getClustering().getClusters(),
            new LouvainClustering<>(g, 1.0, new Random(99)).getClustering().getClusters());
    }

    @Test
    public void testHigherResolutionGivesMoreCommunities()
    {
        Graph<Integer, DefaultEdge> g = karateClub();
        int low = new LeidenClustering<>(g, 0.2, new Random(5), Quality.MODULARITY)
            .getClustering().getNumberClusters();
        int high = new LeidenClustering<>(g, 3.0, new Random(5), Quality.MODULARITY)
            .getClustering().getNumberClusters();
        assertTrue(low < high, low + " >= " + high);
    }
}
