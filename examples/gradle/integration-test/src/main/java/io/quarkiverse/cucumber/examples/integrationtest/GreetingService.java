package io.quarkiverse.cucumber.examples.integrationtest;

import jakarta.enterprise.context.ApplicationScoped;

import io.smallrye.mutiny.Uni;

@ApplicationScoped
public class GreetingService {

    public Uni<String> greet(String name) {
        return Uni.createFrom().item("Hello " + name);
    }
}
