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

import java.util.Random;

import org.jgrapht.Graph;

/**
 * The Leiden community detection algorithm for undirected graphs (weighted or unweighted).
 *
 * <p>
 * The algorithm is described in: Traag, V. A., Waltman, L., and van Eck, N. J. "From Louvain to
 * Leiden: guaranteeing well-connected communities." Scientific Reports 9, 5233 (2019).
 *
 * <p>
 * Starting from singleton communities, each iteration repeats the following three phases on a
 * hierarchy of aggregate graphs:
 * <ol>
 * <li><em>Fast local moving of nodes</em>: nodes are visited from a queue and greedily moved to the
 * neighboring community that gives the largest improvement of the quality function. Only the
 * neighbors of a moved node are revisited.</li>
 * <li><em>Refinement</em>: inside each community, nodes start as singletons and are randomly merged
 * into well-connected sub-communities. The probability of a merge is proportional to
 * $\exp(\Delta H / \theta)$, where $\theta$ controls the randomness.</li>
 * <li><em>Aggregation</em>: the refined sub-communities become the nodes of the next aggregate
 * graph, while the non-refined communities provide its initial partition.</li>
 * </ol>
 * Iterations are repeated, starting from the previous result, until the quality no longer improves.
 * Compared to the Louvain method, the refinement step guarantees that every community is
 * connected.
 *
 * <p>
 * Two quality functions are supported:
 * <ul>
 * <li>{@link Quality#MODULARITY}: the modularity with resolution $\gamma$,
 * $Q = \frac{1}{2m} \sum_{ij} (A_{ij} - \gamma \frac{k_i k_j}{2m}) \delta(c_i, c_j)$.</li>
 * <li>{@link Quality#CPM}: the Constant Potts Model, $H = \frac{1}{2} \sum_{ij} (A_{ij} - \gamma
 * n_i n_j) \delta(c_i, c_j)$ where every vertex has size $n_i = 1$. Here $\gamma$ is a density
 * threshold: communities are sets whose internal density exceeds $\gamma$.</li>
 * </ul>
 *
 * <p>
 * The graph must be undirected. Self-loops and multiple edges are supported, the latter being
 * treated as a single edge whose weight is the sum of the weights. Edge weights must be
 * non-negative. The results depend on the {@link Random} instance provided, therefore a seeded
 * generator should be used for reproducible results.
 *
 * @author Hanine Gharsalli
 *
 * @param <V> the graph vertex type
 * @param <E> the graph edge type
 */
public class LeidenClustering<V, E>
    extends MultilevelCommunityClustering<V, E>
{
    /**
     * The quality function optimized by the algorithm.
     */
    public enum Quality
    {
        /** Modularity with a resolution parameter. */
        MODULARITY,
        /** Constant Potts Model. */
        CPM
    }

    /**
     * Create a new clustering algorithm using modularity with resolution 1.0.
     *
     * @param graph the undirected graph
     */
    public LeidenClustering(Graph<V, E> graph)
    {
        this(graph, 1.0, new Random(), Quality.MODULARITY);
    }

    /**
     * Create a new clustering algorithm using modularity.
     *
     * @param graph the undirected graph
     * @param resolution the resolution parameter, positive and finite
     */
    public LeidenClustering(Graph<V, E> graph, double resolution)
    {
        this(graph, resolution, new Random(), Quality.MODULARITY);
    }

    /**
     * Create a new clustering algorithm.
     *
     * @param graph the undirected graph
     * @param resolution the resolution parameter, positive and finite
     * @param rng the random number generator
     * @param quality the quality function to optimize
     * @throws IllegalArgumentException if the graph is not undirected or the resolution is invalid
     */
    public LeidenClustering(Graph<V, E> graph, double resolution, Random rng, Quality quality)
    {
        super(graph, resolution, rng, toObjective(quality));
    }

    private static Objective toObjective(Quality quality)
    {
        java.util.Objects.requireNonNull(quality, "Quality function cannot be null");
        return quality == Quality.CPM ? Objective.CPM : Objective.MODULARITY;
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
        return true;
    }

    @Override
    int maxIterations()
    {
        return 100;
    }
}
