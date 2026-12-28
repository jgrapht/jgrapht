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
import org.jgrapht.alg.interfaces.*;
import org.jgrapht.alg.shortestpath.*;
import org.jgrapht.graph.*;

import java.util.*;

/**
 * Collection of helper methods related to cycles.
 *
 * @author Dimitrios Michail
 */
public abstract class Cycles
{

    private Cycles()
    {
    }

    /**
     * Find a minimum-weight directed cycle through the given vertex. The cycle must contain at
     * least one edge. Self-loops and parallel edges are allowed. All edge weights must be
     * nonnegative.
     * <p>
     * Every cycle through $v$ ends with some incoming edge $(u,v)$. For each such edge we can
     * close a shortest path from $v$ to $u$ with that edge. See
     * <a href="https://courses.grainger.illinois.edu/cs374/sp2020/B/labs/lab_10_b_sol.pdf">CS 374,
     * University of Illinois, Spring 2020, Discussion 10b, problem 1</a>.
     * <p>
     * The running time is that of one single-source {@link DijkstraShortestPath} computation
     * plus $O(\deg^-(v) + k)$ to scan the incoming edges and reconstruct the winning cycle of
     * $k$ edges.
     *
     * @param graph the directed graph
     * @param vertex the vertex at which the cycle starts and ends
     * @param <V> the graph vertex type
     * @param <E> the graph edge type
     * @return a minimum-weight cycle, or {@code null} if no cycle contains the vertex
     * @throws IllegalArgumentException if the graph is not directed, the vertex is missing or
     *         a negative edge weight is encountered
     */
    public static <V, E> GraphPath<V, E> shortestDirectedCycleThrough(Graph<V, E> graph, V vertex)
    {
        GraphTests.requireDirected(graph);
        ShortestPathAlgorithm.SingleSourcePaths<V, E> paths =
            new DijkstraShortestPath<>(graph).getPaths(vertex);
        E closingEdge = null;
        double bestWeight = Double.POSITIVE_INFINITY;
        for (E edge : graph.incomingEdgesOf(vertex)) {
            double weight = paths.getWeight(graph.getEdgeSource(edge)) + graph.getEdgeWeight(edge);
            if (weight < bestWeight) {
                bestWeight = weight;
                closingEdge = edge;
            }
        }
        if (closingEdge == null) {
            return null;
        }
        GraphPath<V, E> path = paths.getPath(graph.getEdgeSource(closingEdge));
        List<E> edges = new ArrayList<>(path.getEdgeList());
        edges.add(closingEdge);
        return new GraphWalk<>(graph, vertex, vertex, edges, bestWeight);
    }

    /**
     * Transform a simple cycle from an edge set representation to a graph path. A simple cycle
     * contains vertices with degrees either zero or two. This method treats directed graphs as
     * undirected.
     *
     * @param graph the graph
     * @param cycle the simple cycle
     * @return the cycle as a graph path
     * @param <V> graph vertex type
     * @param <E> graph edge type
     * @throws IllegalArgumentException if the provided edge set is not a simple cycle (circuit)
     */
    public static <V, E> GraphPath<V, E> simpleCycleToGraphPath(Graph<V, E> graph, List<E> cycle)
    {
        Objects.requireNonNull(graph, "Graph cannot be null");
        Objects.requireNonNull(cycle, "Cycle cannot be null");

        if (cycle.isEmpty()) {
            return null;
        }

        // index
        Map<V, E> firstEdge = new HashMap<>();
        Map<V, E> secondEdge = new HashMap<>();
        for (E e : cycle) {
            V s = graph.getEdgeSource(e);

            if (!firstEdge.containsKey(s)) {
                firstEdge.put(s, e);
            } else {
                if (!secondEdge.containsKey(s)) {
                    secondEdge.put(s, e);
                } else {
                    throw new IllegalArgumentException("Not a simple cycle");
                }
            }

            V t = graph.getEdgeTarget(e);

            if (!firstEdge.containsKey(t)) {
                firstEdge.put(t, e);
            } else {
                if (!secondEdge.containsKey(t)) {
                    secondEdge.put(t, e);
                } else {
                    throw new IllegalArgumentException("Not a simple cycle");
                }
            }
        }

        // traverse
        List<E> edges = new ArrayList<>();
        double weight = 0d;
        E e = cycle.stream().findAny().get();
        edges.add(e);
        weight += graph.getEdgeWeight(e);
        V start = graph.getEdgeSource(e);

        V cur = Graphs.getOppositeVertex(graph, e, start);
        while (!cur.equals(start)) {
            E fe = firstEdge.get(cur);
            if (fe == null) {
                throw new IllegalArgumentException("Not a simple cycle");
            }
            E se = secondEdge.get(cur);
            if (se == null) {
                throw new IllegalArgumentException("Not a simple cycle");
            }
            if (fe.equals(e)) {
                e = se;
            } else if (se.equals(e)) {
                e = fe;
            } else {
                throw new IllegalArgumentException("Not a simple cycle");
            }

            edges.add(e);
            weight += graph.getEdgeWeight(e);
            cur = Graphs.getOppositeVertex(graph, e, cur);
        }

        // return result
        return new GraphWalk<>(graph, start, start, edges, weight);
    }

}
