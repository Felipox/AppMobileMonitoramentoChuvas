package com.example.warningrs.api;

import java.util.Map;

// Corpo do POST: o Gson transforma isso em {"query": "...", "variables": {...}}
public class GraphQLRequest {
    public final String query;
    public final Map<String, String> variables;

    public GraphQLRequest(String query, Map<String, String> variables) {
        this.query = query;
        this.variables = variables;
    }
}
