/*
 * (C) Copyright 2017-2026, by Dimitrios Michail and Contributors.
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
package org.jgrapht.alg.scoring;

import org.jgrapht.*;
import org.jgrapht.alg.interfaces.*;
import org.jgrapht.generate.*;
import org.jgrapht.graph.*;
import org.jgrapht.util.*;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link Coreness}.
 *
 * @author Dimitrios Michail
 */
public class CorenessTest
{
    @Test
    public void testGraph()
    {
        SimpleGraph<String, DefaultEdge> g = new SimpleGraph<>(DefaultEdge.class);

        Graphs.addAllVertices(g, Arrays.asList("a", "b", "c", "d", "e", "f", "g", "h"));
        g.addEdge("b", "c");
        g.addEdge("c", "d");
        g.addEdge("c", "e");
        g.addEdge("e", "f");
        g.addEdge("e", "g");
        g.addEdge("e", "h");
        g.addEdge("f", "g");
        g.addEdge("f", "h");
        g.addEdge("g", "h");

        Coreness<String, DefaultEdge> pr = new Coreness<String, DefaultEdge>(g);

        assertEquals(0, pr.getVertexScore("a"));
        assertEquals(1, pr.getVertexScore("b"));
        assertEquals(1, pr.getVertexScore("c"));
        assertEquals(1, pr.getVertexScore("d"));
        assertEquals(3, pr.getVertexScore("e"));
        assertEquals(3, pr.getVertexScore("f"));
        assertEquals(3, pr.getVertexScore("g"));
        assertEquals(3, pr.getVertexScore("h"));

        assertEquals(3, pr.getDegeneracy());
    }

    @Test
    public void testAnotherGraph()
    {
        SimpleGraph<String, DefaultEdge> g = new SimpleGraph<>(DefaultEdge.class);

        Graphs.addAllVertices(
            g, Arrays.asList("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k"));
        g.addEdge("b", "c");
        g.addEdge("c", "d");
        g.addEdge("c", "e");
        g.addEdge("e", "f");
        g.addEdge("e", "g");
        g.addEdge("e", "h");
        g.addEdge("f", "g");
        g.addEdge("f", "h");
        g.addEdge("f", "i");
        g.addEdge("g", "h");
        g.addEdge("i", "j");
        g.addEdge("i", "k");
        g.addEdge("j", "k");

        Coreness<String, DefaultEdge> pr = new Coreness<String, DefaultEdge>(g);

        assertEquals(0, pr.getVertexScore("a"));
        assertEquals(1, pr.getVertexScore("b"));
        assertEquals(1, pr.getVertexScore("c"));
        assertEquals(1, pr.getVertexScore("d"));
        assertEquals(3, pr.getVertexScore("e"));
        assertEquals(3, pr.getVertexScore("f"));
        assertEquals(3, pr.getVertexScore("g"));
        assertEquals(3, pr.getVertexScore("h"));
        assertEquals(2, pr.getVertexScore("i"));
        assertEquals(2, pr.getVertexScore("j"));
        assertEquals(2, pr.getVertexScore("k"));

        assertEquals(3, pr.getDegeneracy());
    }

    @Test
    public void testRandomGraphsAgainstDefinition()
    {
        Random rng = new Random(17);
        for (int i = 0; i < 50; i++) {
            Graph<Integer, DefaultEdge> g = new SimpleGraph<>(
                SupplierUtil.createIntegerSupplier(), SupplierUtil.DEFAULT_EDGE_SUPPLIER, false);
            new GnpRandomGraphGenerator<Integer, DefaultEdge>(40, rng.nextDouble() / 2, rng, false)
                .generateGraph(g);

            Coreness<Integer, DefaultEdge> coreness = new Coreness<>(g);
            Map<Integer, Integer> expected = computeCorenessByDefinition(g);

            assertEquals(expected, coreness.getScores());
            assertEquals(Collections.max(expected.values()), coreness.getDegeneracy());
        }
    }

    /**
     * For each $k$, repeatedly delete all vertices of degree less than $k$. The remaining vertices
     * have coreness at least $k$.
     */
    private static Map<Integer, Integer> computeCorenessByDefinition(Graph<Integer, DefaultEdge> g)
    {
        Map<Integer, Integer> result = new HashMap<>();
        Graph<Integer, DefaultEdge> core = new AsSubgraph<>(g);
        for (int k = 0; !core.vertexSet().isEmpty(); k++) {
            List<Integer> toRemove;
            do {
                toRemove = new ArrayList<>();
                for (Integer v : core.vertexSet()) {
                    if (core.degreeOf(v) < k) {
                        toRemove.add(v);
                    }
                }
                core.removeAllVertices(toRemove);
            } while (!toRemove.isEmpty());

            for (Integer v : core.vertexSet()) {
                result.put(v, k);
            }
        }
        return result;
    }

    @Test
    public void testSingletonGraph()
    {
        SimpleGraph<String, DefaultEdge> g = new SimpleGraph<>(DefaultEdge.class);

        Graphs.addAllVertices(g, Arrays.asList("a"));

        Coreness<String, DefaultEdge> pr = new Coreness<String, DefaultEdge>(g);

        assertEquals(0, pr.getVertexScore("a"));
        assertEquals(0, pr.getDegeneracy());
    }

    @Test
    public void testEmptyGraph()
    {
        SimpleGraph<String, DefaultEdge> g = new SimpleGraph<>(DefaultEdge.class);

        VertexScoringAlgorithm<String, Integer> pr = new Coreness<>(g);

        assertTrue(pr.getScores().isEmpty());
    }

    @Test
    public void testNonExistantVertex()
    {
        SimpleGraph<String, DefaultEdge> g = new SimpleGraph<>(DefaultEdge.class);

        g.addVertex("a");

        VertexScoringAlgorithm<String, Integer> pr = new Coreness<>(g);

        assertThrows(IllegalArgumentException.class, () -> pr.getVertexScore("unknown"));
    }

    @Test
    public void testBadParameters()
    {
        assertThrows(NullPointerException.class, () -> new Coreness<>(null));
    }

}
