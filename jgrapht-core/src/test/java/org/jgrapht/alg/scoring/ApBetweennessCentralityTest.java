/*
 * (C) Copyright 2020-2026, by Dimitrios Michail and Contributors.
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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.apfloat.Apfloat;
import org.jgrapht.Graph;
import org.jgrapht.Graphs;
import org.jgrapht.alg.interfaces.VertexScoringAlgorithm;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.DefaultWeightedEdge;
import org.jgrapht.graph.SimpleDirectedGraph;
import org.jgrapht.graph.WeightedPseudograph;
import org.junit.jupiter.api.Test;

public class ApBetweennessCentralityTest
{

    @Test
    public void testNoOverflow()
    {
        final Graph<Integer, DefaultEdge> g = new SimpleDirectedGraph<>(DefaultEdge.class);
        for (int i = 0; i < 3300; i++)
            g.addVertex(i);
        for (int i = 0; i < 3290; i++)
            for (int j = 0; j < 10; j++)
                g.addEdge(i, i - i % 10 + 10 + j);
        VertexScoringAlgorithm<Integer, Apfloat> bc = new ApBetweennessCentrality<>(g);
        Map<Integer, Apfloat> scores = bc.getScores();

        assertEquals(scores.get(9), new Apfloat(0));
        assertEquals(scores.get(10), new Apfloat("3.28e3"));
        assertEquals(scores.get(3289), new Apfloat("3.28e3"));
        assertEquals(scores.get(3290), new Apfloat("0"));
    }

    @Test
    public void testUndirectedPathWithZeroWeights()
    {
        Graph<Integer, DefaultWeightedEdge> g =
            new WeightedPseudograph<>(DefaultWeightedEdge.class);
        Graphs.addEdgeWithVertices(g, 0, 1, 0d);
        Graphs.addEdgeWithVertices(g, 1, 2, 1d);
        Graphs.addEdgeWithVertices(g, 2, 3, 0d);
        Graphs.addEdgeWithVertices(g, 3, 4, 0d);
        Graphs.addEdgeWithVertices(g, 2, 2, 0d); // self-loop

        ApBetweennessCentrality<Integer, DefaultWeightedEdge> bc = new ApBetweennessCentrality<>(g);

        assertEquals(0.0, bc.getVertexScore(0).doubleValue(), 1e-9);
        assertEquals(3.0, bc.getVertexScore(1).doubleValue(), 1e-9);
        assertEquals(4.0, bc.getVertexScore(2).doubleValue(), 1e-9);
        assertEquals(3.0, bc.getVertexScore(3).doubleValue(), 1e-9);
        assertEquals(0.0, bc.getVertexScore(4).doubleValue(), 1e-9);
    }

}
