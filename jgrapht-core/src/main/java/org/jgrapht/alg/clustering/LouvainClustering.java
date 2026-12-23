/*
 * (C) Copyright 2025-2026, by Rayene Abbassi and Contributors.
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

import java.util.Random;

import org.jgrapht.Graph;

/**
 * The Louvain community detection algorithm for undirected graphs (weighted or unweighted).
 *
 * <p>
 * The algorithm is described in: Blondel, V. D., Guillaume, J.-L., Lambiotte, R., and Lefebvre, E.
 * "Fast unfolding of communities in large networks." Journal of Statistical Mechanics: Theory and
 * Experiment 2008(10), P10008 (2008).
 *
 * <p>
 * The algorithm repeats two phases. In the first phase every vertex starts in its own community
 * and vertices are greedily moved to the neighboring community that gives the largest increase of
 * modularity. In the second phase the communities are collapsed into the vertices of a new,
 * smaller graph. The two phases are repeated until modularity cannot be improved further.
 *
 * <p>
 * The modularity is
 * $Q = \frac{1}{2m} \sum_{ij} (A_{ij} - \gamma \frac{k_i k_j}{2m}) \delta(c_i, c_j)$ where
 * $\gamma$ is a resolution parameter: larger values result in smaller communities. Note that the
 * Louvain method may produce communities which are internally disconnected. The
 * {@link LeidenClustering} algorithm avoids this problem.
 *
 * <p>
 * The graph must be undirected. Self-loops and multiple edges are supported, the latter being
 * treated as a single edge whose weight is the sum of the weights. Edge weights must be
 * non-negative. The results depend on the {@link Random} instance provided, therefore a seeded
 * generator should be used for reproducible results.
 *
 * @author Rayene Abbassi
 *
 * @param <V> the graph vertex type
 * @param <E> the graph edge type
 */
public class LouvainClustering<V, E>
    extends MultilevelCommunityClustering<V, E>
{
    /**
     * Create a new clustering algorithm with resolution 1.0.
     *
     * @param graph the undirected graph
     */
    public LouvainClustering(Graph<V, E> graph)
    {
        this(graph, 1.0);
    }

    /**
     * Create a new clustering algorithm.
     *
     * @param graph the undirected graph
     * @param resolution the resolution parameter, positive and finite
     */
    public LouvainClustering(Graph<V, E> graph, double resolution)
    {
        this(graph, resolution, new Random());
    }

    /**
     * Create a new clustering algorithm.
     *
     * @param graph the undirected graph
     * @param resolution the resolution parameter, positive and finite
     * @param rng the random number generator
     * @throws IllegalArgumentException if the graph is not undirected or the resolution is invalid
     */
    public LouvainClustering(Graph<V, E> graph, double resolution, Random rng)
    {
        super(graph, resolution, rng, Objective.MODULARITY);
    }

    /**
     * Compute the clustering. The result is cached, thus subsequent calls return the same
     * instance.
     *
     * @return the clustering
     * @throws IllegalArgumentException if an edge weight is negative, NaN or infinite
     */
    @Override
    public Clustering<V> getClustering()
    {
        return super.getClustering();
    }

    @Override
    boolean useRefinement()
    {
        return false;
    }

    @Override
    int maxIterations()
    {
        return 1;
    }
}
