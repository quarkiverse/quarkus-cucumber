package io.quarkiverse.cucumber.examples.integrationtest;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;

import io.smallrye.mutiny.Uni;

@Path("/hello")
public class GreetingResource {

    @Inject
    GreetingService greetingService;

    @GET
    @Path("/{name}")
    public Uni<String> hello(@PathParam("name") String name) {
        return greetingService.greet(name);
    }
}
