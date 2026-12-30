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
package org.jgrapht.alg.cycle;

import org.jgrapht.*;
import org.jgrapht.graph.*;
import org.junit.jupiter.api.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link Cycles}.
 *
 * @author Dimitrios Michail
 */
public class CyclesTest
{
    @Test
    public void testShortestDirectedCycleThroughVertex()
    {
        Graph<String, DefaultWeightedEdge> graph =
            new DirectedWeightedPseudograph<>(DefaultWeightedEdge.class);
        Graphs.addEdgeWithVertices(graph, "a", "a", 9);
        Graphs.addEdgeWithVertices(graph, "a", "b", 1);
        Graphs.addEdgeWithVertices(graph, "b", "a", 5);
        Graphs.addEdgeWithVertices(graph, "b", "c", 1);
        Graphs.addEdgeWithVertices(graph, "c", "a", 8);
        DefaultWeightedEdge last = Graphs.addEdgeWithVertices(graph, "c", "a", 1);

        GraphPath<String, DefaultWeightedEdge> cycle =
            Cycles.shortestDirectedCycleThrough(graph, "a");

        assertEquals(List.of("a", "b", "c", "a"), cycle.getVertexList());
        assertEquals(last, cycle.getEdgeList().get(2));
        assertEquals(3d, cycle.getWeight());
    }

    @Test
    public void testShortestDirectedCycleIsSelfLoop()
    {
        Graph<Integer, DefaultWeightedEdge> graph =
            new DirectedWeightedPseudograph<>(DefaultWeightedEdge.class);
        DefaultWeightedEdge loop = Graphs.addEdgeWithVertices(graph, 0, 0, 0);

        GraphPath<Integer, DefaultWeightedEdge> cycle =
            Cycles.shortestDirectedCycleThrough(graph, 0);

        assertEquals(List.of(loop), cycle.getEdgeList());
        assertEquals(0d, cycle.getWeight());
    }

    @Test
    public void testNoDirectedCycleThroughVertex()
    {
        Graph<Integer, DefaultEdge> graph = new SimpleDirectedGraph<>(DefaultEdge.class);
        Graphs.addEdgeWithVertices(graph, 0, 1);
        Graphs.addEdgeWithVertices(graph, 1, 2);
        Graphs.addEdgeWithVertices(graph, 2, 1);
        Graphs.addEdgeWithVertices(graph, 3, 0);

        assertNull(Cycles.shortestDirectedCycleThrough(graph, 0));
        assertNull(Cycles.shortestDirectedCycleThrough(graph, 3));
        assertEquals(2d, Cycles.shortestDirectedCycleThrough(graph, 1).getWeight());
    }

    @Test
    public void testShortestDirectedCycleRejectsUndirectedGraph()
    {
        Graph<Integer, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
        Graphs.addEdgeWithVertices(graph, 0, 1);

        assertThrows(
            IllegalArgumentException.class, () -> Cycles.shortestDirectedCycleThrough(graph, 0));
    }

    @Test
    public void testUndirected1()
    {
        Graph<Integer, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
        List<DefaultEdge> cycle = new ArrayList<>();
        cycle.add(Graphs.addEdgeWithVertices(graph, 0, 1));
        cycle.add(Graphs.addEdgeWithVertices(graph, 1, 2));
        cycle.add(Graphs.addEdgeWithVertices(graph, 2, 0));

        GraphPath<Integer, DefaultEdge> graphPath = Cycles.simpleCycleToGraphPath(graph, cycle);

        assertEquals(graphPath.getStartVertex(), graphPath.getEndVertex());
        assertUndirectedCycle(graphPath.getGraph(), graphPath.getEdgeList());
    }

    @Test
    public void testUndirected2()
    {
        Graph<Integer, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
        List<DefaultEdge> cycle = new ArrayList<>();
        cycle.add(Graphs.addEdgeWithVertices(graph, 1, 2));
        cycle.add(Graphs.addEdgeWithVertices(graph, 3, 4));
        cycle.add(Graphs.addEdgeWithVertices(graph, 0, 1));
        cycle.add(Graphs.addEdgeWithVertices(graph, 4, 5));
        cycle.add(Graphs.addEdgeWithVertices(graph, 5, 0));
        cycle.add(Graphs.addEdgeWithVertices(graph, 2, 3));
        Graphs.addEdgeWithVertices(graph, 5, 6);
        Graphs.addEdgeWithVertices(graph, 6, 7);

        GraphPath<Integer, DefaultEdge> graphPath = Cycles.simpleCycleToGraphPath(graph, cycle);

        assertEquals(graphPath.getStartVertex(), graphPath.getEndVertex());
        assertUndirectedCycle(graphPath.getGraph(), graphPath.getEdgeList());
    }

    @Test
    public void testSelfLoop1()
    {
        Graph<Integer, DefaultEdge> graph = new Pseudograph<>(DefaultEdge.class);
        List<DefaultEdge> cycle = new ArrayList<>();
        cycle.add(Graphs.addEdgeWithVertices(graph, 0, 0));

        GraphPath<Integer, DefaultEdge> graphPath = Cycles.simpleCycleToGraphPath(graph, cycle);

        assertEquals(graphPath.getStartVertex(), graphPath.getEndVertex());
        assertUndirectedCycle(graphPath.getGraph(), graphPath.getEdgeList());
    }

    @Test
    public void testDirected1()
    {
        Graph<Integer, DefaultEdge> graph = new DirectedPseudograph<>(DefaultEdge.class);
        List<DefaultEdge> cycle = new ArrayList<>();
        cycle.add(Graphs.addEdgeWithVertices(graph, 0, 1));
        cycle.add(Graphs.addEdgeWithVertices(graph, 3, 2));
        cycle.add(Graphs.addEdgeWithVertices(graph, 3, 4));
        cycle.add(Graphs.addEdgeWithVertices(graph, 1, 2));
        cycle.add(Graphs.addEdgeWithVertices(graph, 0, 4));

        GraphPath<Integer, DefaultEdge> graphPath = Cycles.simpleCycleToGraphPath(graph, cycle);

        assertEquals(graphPath.getStartVertex(), graphPath.getEndVertex());
        assertUndirectedCycle(graphPath.getGraph(), graphPath.getEdgeList());
    }

    @Test
    public void testUndirectedNotSimple1()
    {
        assertThrows(IllegalArgumentException.class, () -> {
            Graph<Integer, DefaultEdge> graph = new SimpleGraph<>(DefaultEdge.class);
            List<DefaultEdge> cycle = new ArrayList<>();
            cycle.add(Graphs.addEdgeWithVertices(graph, 0, 1));
            cycle.add(Graphs.addEdgeWithVertices(graph, 1, 2));
            cycle.add(Graphs.addEdgeWithVertices(graph, 2, 0));
            cycle.add(Graphs.addEdgeWithVertices(graph, 2, 3));
            cycle.add(Graphs.addEdgeWithVertices(graph, 3, 4));
            cycle.add(Graphs.addEdgeWithVertices(graph, 4, 2));

            Cycles.simpleCycleToGraphPath(graph, cycle);
        });
    }

    // assert that a list of edges is a cycle (without respecting edge directions)
    private void assertUndirectedCycle(Graph<Integer, DefaultEdge> g, List<DefaultEdge> edges)
    {
        if (edges.isEmpty()) {
            return;
        }

        DefaultEdge prev = null;
        DefaultEdge first = null, last = null;
        Iterator<DefaultEdge> it = edges.iterator();
        Set<DefaultEdge> dupCheck = new HashSet<>();
        while (it.hasNext()) {
            DefaultEdge cur = it.next();
            assertTrue(dupCheck.add(cur));
            if (prev == null) {
                first = cur;
            } else {
                assertTrue(
                    g.getEdgeSource(cur).equals(g.getEdgeSource(prev))
                        || g.getEdgeSource(cur).equals(g.getEdgeTarget(prev))
                        || g.getEdgeTarget(cur).equals(g.getEdgeSource(prev))
                        || g.getEdgeTarget(cur).equals(g.getEdgeTarget(prev)));
            }
            if (!it.hasNext()) {
                last = cur;
            }
            prev = cur;
        }
        if (edges.size() > 1) {
            assertTrue(
                g.getEdgeSource(first).equals(g.getEdgeSource(last))
                    || g.getEdgeSource(first).equals(g.getEdgeTarget(last))
                    || g.getEdgeTarget(first).equals(g.getEdgeSource(last))
                    || g.getEdgeTarget(first).equals(g.getEdgeTarget(last)));
        }
    }

}
