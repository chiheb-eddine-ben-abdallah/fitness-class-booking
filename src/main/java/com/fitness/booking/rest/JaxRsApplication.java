package com.fitness.booking.rest;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/**
 * JAX-RS application root mounted at {@code /api}.
 */
@ApplicationPath("/api")
public class JaxRsApplication extends Application {
}
