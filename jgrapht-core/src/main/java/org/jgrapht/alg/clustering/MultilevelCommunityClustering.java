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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import org.jgrapht.Graph;
import org.jgrapht.GraphTests;
import org.jgrapht.alg.interfaces.ClusteringAlgorithm;

/**
 * Common implementation of the multilevel community detection algorithms Louvain and Leiden.
 *
 * <p>
 * Both algorithms repeat a fast local moving phase and an aggregation phase on a hierarchy of
 * aggregate graphs. They differ only in the partition that is aggregated and in the initial
 * partition of the next level: Louvain aggregates the communities and restarts from singletons,
 * while Leiden first refines the communities and starts the next level from the non-refined
 * partition.
 *
 * @author Hanine Gharsalli
 *
 * @param <V> the graph vertex type
 * @param <E> the graph edge type
 */
abstract class MultilevelCommunityClustering<V, E>
    implements ClusteringAlgorithm<V>
{
    /**
     * The quality function optimized by the algorithm.
     */
    enum Objective
    {
        MODULARITY,
        CPM
    }

    private static final double EPS = 1e-12;
    private static final double THETA = 0.01;

    private final Graph<V, E> graph;
    private final double resolution;
    private final Objective quality;
    private final Random rng;

    private Clustering<V> cached;

    /**
     * Create a new clustering algorithm.
     *
     * @param graph the undirected graph
     * @param resolution the resolution parameter, positive and finite
     * @param rng the random number generator
     * @param quality the quality function to optimize
     * @throws IllegalArgumentException if the graph is not undirected or the resolution is invalid
     */
    MultilevelCommunityClustering(
        Graph<V, E> graph, double resolution, Random rng, Objective quality)
    {
        this.graph = GraphTests.requireUndirected(graph);
        if (!(resolution > 0) || Double.isInfinite(resolution)) {
            throw new IllegalArgumentException("Resolution must be positive and finite");
        }
        this.resolution = resolution;
        this.rng = Objects.requireNonNull(rng, "Random number generator cannot be null");
        this.quality = Objects.requireNonNull(quality, "Quality function cannot be null");
    }

    /**
     * Whether communities are refined before aggregation (Leiden) or aggregated directly
     * (Louvain).
     *
     * @return true if the refinement phase is used
     */
    abstract boolean useRefinement();

    /**
     * Maximum number of times the whole multilevel procedure is repeated, each time starting from
     * the previous result.
     *
     * @return the maximum number of iterations
     */
    abstract int maxIterations();

    /**
     * Another iteration is kept only if it improves the quality by more than this fraction of
     * $\max(1, |quality|)$.
     *
     * @return the relative tolerance
     */
    double tolerance()
    {
        return EPS;
    }

    /**
     * Compute the clustering. The result is cached.
     *
     * @return the clustering
     * @throws IllegalArgumentException if an edge weight is negative, NaN or infinite
     */
    @Override
    public Clustering<V> getClustering()
    {
        if (cached == null) {
            cached = new ClusteringImpl<>(new Impl().run());
        }
        return cached;
    }

    /**
     * A weighted undirected graph in compressed adjacency form. Nodes are numbered from zero.
     * Self-loops are kept apart from the adjacency lists.
     */
    private static final class Level
    {
        final int n;
        final int[] start;
        final int[] nbr;
        final double[] wgt;
        /** Weight of the self-loop of a node; counted once. */
        final double[] selfLoop;
        /** Size of a node, used as node weight by the quality function. */
        final double[] size;

        Level(int n, int[] start, int[] nbr, double[] wgt, double[] selfLoop, double[] size)
        {
            this.n = n;
            this.start = start;
            this.nbr = nbr;
            this.wgt = wgt;
            this.selfLoop = selfLoop;
            this.size = size;
        }

        /**
         * Build a level from a map-based adjacency structure.
         */
        static Level of(List<Map<Integer, Double>> adj, double[] selfLoop, double[] size)
        {
            int n = adj.size();
            int[] start = new int[n + 1];
            for (int i = 0; i < n; i++) {
                start[i + 1] = start[i] + adj.get(i).size();
            }
            int[] nbr = new int[start[n]];
            double[] wgt = new double[start[n]];
            for (int i = 0; i < n; i++) {
                int pos = start[i];
                for (Map.Entry<Integer, Double> e : adj.get(i).entrySet()) {
                    nbr[pos] = e.getKey();
                    wgt[pos] = e.getValue();
                    pos++;
                }
            }
            return new Level(n, start, nbr, wgt, selfLoop, size);
        }

        /**
         * Collapse the nodes according to a partition. Node sizes are summed.
         *
         * @param part the partition with labels in [0, k)
         * @param k the number of parts
         */
        Level aggregate(int[] part, int k)
        {
            List<Map<Integer, Double>> adj = new ArrayList<>(k);
            for (int i = 0; i < k; i++) {
                adj.add(new HashMap<>());
            }
            double[] newSelf = new double[k];
            double[] newSize = new double[k];
            for (int v = 0; v < n; v++) {
                int cv = part[v];
                newSize[cv] += size[v];
                newSelf[cv] += selfLoop[v];
                for (int i = start[v]; i < start[v + 1]; i++) {
                    int u = nbr[i];
                    if (u < v) {
                        continue; // every edge is seen from both endpoints
                    }
                    int cu = part[u];
                    if (cu == cv) {
                        newSelf[cv] += wgt[i];
                    } else {
                        adj.get(cv).merge(cu, wgt[i], Double::sum);
                        adj.get(cu).merge(cv, wgt[i], Double::sum);
                    }
                }
            }
            return of(adj, newSelf, newSize);
        }
    }

    /**
     * The actual algorithm. A fresh instance holds the state of a single run.
     */
    private final class Impl
    {
        /** Quality scaling: gain of moving v to C is w(v,C) - gamma * size(v) * size(C). */
        private double gamma;

        List<Set<V>> run()
        {
            List<V> vertices = new ArrayList<>(graph.vertexSet());
            int n = vertices.size();
            if (n == 0) {
                return Collections.emptyList();
            }
            Map<V, Integer> index = new HashMap<>();
            for (int i = 0; i < n; i++) {
                index.put(vertices.get(i), i);
            }

            Level level0 = buildLevel(vertices, index);

            double totalStrength = 0;
            for (int v = 0; v < n; v++) {
                totalStrength += level0.size[v];
            }
            if (quality == Objective.MODULARITY) {
                if (totalStrength <= 0) {
                    return singletons(vertices);
                }
                gamma = resolution / totalStrength;
            } else {
                gamma = resolution;
            }

            int[] comm = new int[n];
            for (int i = 0; i < n; i++) {
                comm[i] = i;
            }
            double best = quality(level0, comm);
            for (int iter = 0; iter < maxIterations(); iter++) {
                int[] next = iterate(level0, comm);
                double q = quality(level0, next);
                if (q <= best + tolerance() * Math.max(1.0, Math.abs(best))) {
                    break;
                }
                best = q;
                comm = next;
            }
            return toClusters(vertices, comm);
        }

        /**
         * Build the first level. For modularity the node size is its weighted degree, for CPM it
         * is one.
         */
        private Level buildLevel(List<V> vertices, Map<V, Integer> index)
        {
            int n = vertices.size();
            List<Map<Integer, Double>> adj = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                adj.add(new HashMap<>());
            }
            double[] selfLoop = new double[n];
            double[] strength = new double[n];
            boolean weighted = graph.getType().isWeighted();
            for (E e : graph.edgeSet()) {
                double w = weighted ? graph.getEdgeWeight(e) : 1.0;
                if (!(w >= 0)) {
                    throw new IllegalArgumentException("Edge weights must be non-negative");
                }
                if (Double.isInfinite(w)) {
                    throw new IllegalArgumentException("Edge weights must be finite");
                }
                int u = index.get(graph.getEdgeSource(e));
                int v = index.get(graph.getEdgeTarget(e));
                if (w == 0) {
                    continue; // a zero weight edge neither attracts nor connects
                }
                if (u == v) {
                    selfLoop[u] += w;
                    strength[u] += 2 * w;
                } else {
                    adj.get(u).merge(v, w, Double::sum);
                    adj.get(v).merge(u, w, Double::sum);
                    strength[u] += w;
                    strength[v] += w;
                }
            }
            double[] size;
            if (quality == Objective.MODULARITY) {
                size = strength;
            } else {
                size = new double[n];
                Arrays.fill(size, 1.0);
            }
            return Level.of(adj, selfLoop, size);
        }

        /**
         * One full Leiden iteration over the hierarchy of aggregate graphs.
         *
         * @param level0 the original graph
         * @param initial the initial partition of the original graph
         * @return the resulting partition of the original graph, labels in [0, k)
         */
        private int[] iterate(Level level0, int[] initial)
        {
            int n0 = level0.n;
            int[] membership = new int[n0]; // original node -> node of the current level
            for (int i = 0; i < n0; i++) {
                membership[i] = i;
            }
            Level level = level0;
            int[] comm = relabel(initial);

            while (true) {
                moveNodesFast(level, comm);
                int k = relabelInPlace(comm);
                if (k == level.n) {
                    break; // every node is in its own community
                }
                int[] refined;
                int kr;
                int[] nextComm;
                if (useRefinement()) {
                    refined = refine(level, comm, k);
                    kr = relabelInPlace(refined);
                    if (kr == level.n) {
                        break; // refinement does not allow any further aggregation
                    }
                    nextComm = new int[kr];
                    for (int v = 0; v < level.n; v++) {
                        nextComm[refined[v]] = comm[v];
                    }
                } else {
                    refined = comm;
                    kr = k;
                    nextComm = new int[kr];
                    for (int i = 0; i < kr; i++) {
                        nextComm[i] = i;
                    }
                }
                for (int i = 0; i < n0; i++) {
                    membership[i] = refined[membership[i]];
                }
                level = level.aggregate(refined, kr);
                comm = nextComm;
            }

            int[] result = new int[n0];
            for (int i = 0; i < n0; i++) {
                result[i] = comm[membership[i]];
            }
            relabelInPlace(result);
            return result;
        }

        /**
         * Move nodes between communities until no single move improves the quality. Only the
         * neighbors of nodes that moved are revisited.
         */
        private void moveNodesFast(Level g, int[] comm)
        {
            int n = g.n;
            double[] commSize = new double[n];
            int[] commCount = new int[n];
            for (int v = 0; v < n; v++) {
                commSize[comm[v]] += g.size[v];
                commCount[comm[v]]++;
            }
            ArrayDeque<Integer> emptyComms = new ArrayDeque<>();
            for (int c = 0; c < n; c++) {
                if (commCount[c] == 0) {
                    emptyComms.push(c);
                }
            }

            int[] order = shuffledOrder(n);
            ArrayDeque<Integer> queue = new ArrayDeque<>(n);
            boolean[] inQueue = new boolean[n];
            for (int v : order) {
                queue.add(v);
                inQueue[v] = true;
            }

            double[] weightTo = new double[n];
            boolean[] touched = new boolean[n];
            int[] touchedList = new int[n];

            while (!queue.isEmpty()) {
                int v = queue.poll();
                inQueue[v] = false;
                int old = comm[v];

                int numTouched = 0;
                for (int i = g.start[v]; i < g.start[v + 1]; i++) {
                    int c = comm[g.nbr[i]];
                    if (!touched[c]) {
                        touched[c] = true;
                        touchedList[numTouched++] = c;
                    }
                    weightTo[c] += g.wgt[i];
                }

                // isolate v
                commSize[old] -= g.size[v];
                commCount[old]--;

                int bestComm = old;
                double bestGain = weightTo[old] - gamma * g.size[v] * commSize[old];
                for (int j = 0; j < numTouched; j++) {
                    int c = touchedList[j];
                    double gain = weightTo[c] - gamma * g.size[v] * commSize[c];
                    if (gain > bestGain + EPS) {
                        bestGain = gain;
                        bestComm = c;
                    }
                }
                // moving to an empty community has a gain of zero
                if (bestGain < -EPS && !emptyComms.isEmpty() && commCount[old] > 0) {
                    bestComm = emptyComms.pop();
                    bestGain = 0;
                }

                commSize[bestComm] += g.size[v];
                commCount[bestComm]++;
                if (commCount[old] == 0 && bestComm != old) {
                    emptyComms.push(old);
                }

                for (int j = 0; j < numTouched; j++) {
                    int c = touchedList[j];
                    weightTo[c] = 0;
                    touched[c] = false;
                }

                if (bestComm != old) {
                    comm[v] = bestComm;
                    for (int i = g.start[v]; i < g.start[v + 1]; i++) {
                        int u = g.nbr[i];
                        if (comm[u] != bestComm && !inQueue[u]) {
                            queue.add(u);
                            inQueue[u] = true;
                        }
                    }
                }
            }
        }

        /**
         * Refine a partition. Inside each community, nodes start as singletons and are merged
         * randomly into well-connected sub-communities. Merges never cross community boundaries.
         *
         * @return the refined partition; labels are unique but not necessarily consecutive
         */
        private int[] refine(Level g, int[] comm, int k)
        {
            int n = g.n;
            int[] refined = new int[n];
            double[] refinedSize = new double[n];
            double[] refinedExternal = new double[n]; // w(C, S \ C) for a refined community C in S
            int[] refinedCount = new int[n];
            for (int v = 0; v < n; v++) {
                refined[v] = v;
                refinedSize[v] = g.size[v];
                refinedCount[v] = 1;
            }

            double[] commSize = new double[k];
            for (int v = 0; v < n; v++) {
                commSize[comm[v]] += g.size[v];
            }
            // w(v, S \ v) for every node, with S the community of v
            for (int v = 0; v < n; v++) {
                double w = 0;
                for (int i = g.start[v]; i < g.start[v + 1]; i++) {
                    if (comm[g.nbr[i]] == comm[v]) {
                        w += g.wgt[i];
                    }
                }
                refinedExternal[v] = w;
            }

            // group nodes by community
            int[] groupStart = new int[k + 1];
            for (int v = 0; v < n; v++) {
                groupStart[comm[v] + 1]++;
            }
            for (int c = 0; c < k; c++) {
                groupStart[c + 1] += groupStart[c];
            }
            int[] members = new int[n];
            int[] fill = Arrays.copyOf(groupStart, k);
            for (int v : shuffledOrder(n)) {
                members[fill[comm[v]]++] = v;
            }

            double[] weightTo = new double[n];
            boolean[] touched = new boolean[n];
            int[] touchedList = new int[n];
            int[] candidates = new int[n];
            double[] gains = new double[n];

            for (int c = 0; c < k; c++) {
                double sizeS = commSize[c];
                for (int p = groupStart[c]; p < groupStart[c + 1]; p++) {
                    int v = members[p];
                    if (refinedCount[refined[v]] != 1) {
                        continue; // already merged with another node
                    }
                    // v must be well connected to the rest of its community
                    if (refinedExternal[v] < gamma * g.size[v] * (sizeS - g.size[v]) - EPS) {
                        continue;
                    }

                    int numTouched = 0;
                    for (int i = g.start[v]; i < g.start[v + 1]; i++) {
                        int u = g.nbr[i];
                        if (comm[u] != c) {
                            continue;
                        }
                        int r = refined[u];
                        if (!touched[r]) {
                            touched[r] = true;
                            touchedList[numTouched++] = r;
                        }
                        weightTo[r] += g.wgt[i];
                    }

                    // candidates: staying alone, or joining a well-connected sub-community
                    int numCand = 0;
                    candidates[numCand] = refined[v];
                    gains[numCand] = 0;
                    numCand++;
                    double maxGain = 0;
                    for (int j = 0; j < numTouched; j++) {
                        int r = touchedList[j];
                        if (r == refined[v]) {
                            continue;
                        }
                        boolean wellConnected = refinedExternal[r] >= gamma * refinedSize[r]
                            * (sizeS - refinedSize[r]) - EPS;
                        if (!wellConnected) {
                            continue;
                        }
                        double gain = weightTo[r] - gamma * g.size[v] * refinedSize[r];
                        if (gain >= 0) {
                            candidates[numCand] = r;
                            gains[numCand] = gain;
                            numCand++;
                            maxGain = Math.max(maxGain, gain);
                        }
                    }

                    int chosen = candidates[0];
                    if (numCand > 1) {
                        double total = 0;
                        for (int j = 0; j < numCand; j++) {
                            gains[j] = Math.exp((gains[j] - maxGain) / THETA);
                            total += gains[j];
                        }
                        double r = rng.nextDouble() * total;
                        chosen = candidates[numCand - 1];
                        for (int j = 0; j < numCand; j++) {
                            r -= gains[j];
                            if (r < 0) {
                                chosen = candidates[j];
                                break;
                            }
                        }
                    }

                    if (chosen != refined[v]) {
                        int from = refined[v];
                        double wToChosen = weightTo[chosen];
                        refinedExternal[chosen] =
                            refinedExternal[chosen] + refinedExternal[from] - 2 * wToChosen;
                        refinedSize[chosen] += g.size[v];
                        refinedCount[chosen]++;
                        refinedCount[from]--;
                        refinedSize[from] = 0;
                        refined[v] = chosen;
                    }

                    for (int j = 0; j < numTouched; j++) {
                        weightTo[touchedList[j]] = 0;
                        touched[touchedList[j]] = false;
                    }
                }
            }
            return refined;
        }

        /**
         * Compute the quality of a partition: the sum over communities of the internal edge
         * weight minus $\gamma \cdot size^2 / 2$.
         */
        private double quality(Level g, int[] comm)
        {
            Map<Integer, double[]> acc = new HashMap<>(); // community -> {internal, size}
            for (int v = 0; v < g.n; v++) {
                double[] a = acc.computeIfAbsent(comm[v], x -> new double[2]);
                a[0] += g.selfLoop[v];
                a[1] += g.size[v];
                for (int i = g.start[v]; i < g.start[v + 1]; i++) {
                    int u = g.nbr[i];
                    if (u > v && comm[u] == comm[v]) {
                        a[0] += g.wgt[i];
                    }
                }
            }
            double q = 0;
            for (double[] a : acc.values()) {
                q += a[0] - gamma * a[1] * a[1] / 2.0;
            }
            return q;
        }

        private int[] shuffledOrder(int n)
        {
            int[] order = new int[n];
            for (int i = 0; i < n; i++) {
                order[i] = i;
            }
            for (int i = n - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                int t = order[i];
                order[i] = order[j];
                order[j] = t;
            }
            return order;
        }

        private int[] relabel(int[] a)
        {
            int[] copy = a.clone();
            relabelInPlace(copy);
            return copy;
        }

        /** Renumber labels to 0..k-1 in order of first appearance and return k. */
        private int relabelInPlace(int[] a)
        {
            Map<Integer, Integer> map = new HashMap<>();
            for (int i = 0; i < a.length; i++) {
                Integer id = map.get(a[i]);
                if (id == null) {
                    id = map.size();
                    map.put(a[i], id);
                }
                a[i] = id;
            }
            return map.size();
        }

        private List<Set<V>> singletons(List<V> vertices)
        {
            List<Set<V>> result = new ArrayList<>(vertices.size());
            for (V v : vertices) {
                result.add(Collections.singleton(v));
            }
            return result;
        }

        private List<Set<V>> toClusters(List<V> vertices, int[] comm)
        {
            Map<Integer, Set<V>> groups = new LinkedHashMap<>();
            for (int i = 0; i < comm.length; i++) {
                groups.computeIfAbsent(comm[i], x -> new LinkedHashSet<>()).add(vertices.get(i));
            }
            return new ArrayList<>(groups.values());
        }
    }
}
