package com.clinware.stack;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class StackResourceTest {

    @BeforeEach
    void clearStack() {
        given().delete("/api/stack").then().statusCode(200);
    }

    @Test
    void emptyStateContract() {
        given().get("/api/stack").then()
                .statusCode(200)
                .body("items", empty())
                .body("size", is(0))
                .body("top", nullValue())
                .body("min", nullValue());
    }

    @Test
    void pushPeekMinPopClearLifecycle() {
        given().contentType(ContentType.JSON).body("{\"value\":\"5\"}")
                .post("/api/stack/push").then()
                .statusCode(200)
                .body("items", contains("5"))
                .body("size", is(1))
                .body("top", is("5"))
                .body("min", is("5"));

        given().contentType(ContentType.JSON).body("{\"value\":\"2\"}")
                .post("/api/stack/push").then().statusCode(200);

        given().contentType(ContentType.JSON).body("{\"value\":\"8\"}")
                .post("/api/stack/push").then()
                .statusCode(200)
                .body("items", contains("5", "2", "8"))
                .body("size", is(3))
                .body("top", is("8"))
                .body("min", is("2"));

        given().get("/api/stack/peek").then()
                .statusCode(200)
                .body("value", is("8"));

        given().get("/api/stack/min").then()
                .statusCode(200)
                .body("value", is("2"));

        given().post("/api/stack/pop").then()
                .statusCode(200)
                .body("popped", is("8"))
                .body("state.items", contains("5", "2"))
                .body("state.size", is(2))
                .body("state.top", is("2"))
                .body("state.min", is("2"));

        given().delete("/api/stack").then()
                .statusCode(200)
                .body("items", empty())
                .body("size", is(0))
                .body("top", nullValue())
                .body("min", nullValue());
    }

    @Test
    void preservesFull64BitSignedRangeAsStrings() {
        String max = "9223372036854775807";
        String min = "-9223372036854775808";

        given().contentType(ContentType.JSON).body("{\"value\":\"" + max + "\"}")
                .post("/api/stack/push").then().statusCode(200);
        given().contentType(ContentType.JSON).body("{\"value\":\"0\"}")
                .post("/api/stack/push").then().statusCode(200);
        given().contentType(ContentType.JSON).body("{\"value\":\"" + min + "\"}")
                .post("/api/stack/push").then()
                .statusCode(200)
                .body("items", contains(max, "0", min))
                .body("top", is(min))
                .body("min", is(min));
    }

    @Test
    void emptyErrorsReturn409() {
        given().post("/api/stack/pop").then()
                .statusCode(409)
                .body("error", is("STACK_EMPTY"));

        given().get("/api/stack/peek").then()
                .statusCode(409)
                .body("error", is("STACK_EMPTY"));

        given().get("/api/stack/min").then()
                .statusCode(409)
                .body("error", is("STACK_EMPTY"));
    }

    @Test
    void invalidPushPayloadsReturn400() {
        given().post("/api/stack/push").then()
                .statusCode(400)
                .body("error", is("INVALID_VALUE"));

        String[] badPayloads = {
                "",
                "{bad",
                "[]",
                "null",
                "{}",
                "{\"value\":null}",
                "{\"value\":42}",
                "{\"value\":true}",
                "{\"value\":\"\"}",
                "{\"value\":\"-0\"}",
                "{\"value\":\"00\"}",
                "{\"value\":\"01\"}",
                "{\"value\":\"-01\"}",
                "{\"value\":\"+1\"}",
                "{\"value\":\" 1\"}",
                "{\"value\":\"1 \"}",
                "{\"value\":\"42\\n\"}",
                "{\"value\":\"1.0\"}",
                "{\"value\":\"1e2\"}",
                "{\"value\":\"9223372036854775808\"}",
                "{\"value\":\"-9223372036854775809\"}"
        };

        for (String payload : badPayloads) {
            given().contentType(ContentType.JSON).body(payload)
                    .post("/api/stack/push").then()
                    .statusCode(400)
                    .body("error", is("INVALID_VALUE"));
        }
    }

    @Test
    void concurrentRequestsAreSafe() throws Exception {
        int threads = 8;
        int opsPerThread = 25;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int tid = t;
                tasks.add(() -> {
                    for (int i = 0; i < opsPerThread; i++) {
                        String val = Integer.toString(tid * 100 + i);
                        given().contentType(ContentType.JSON)
                                .body("{\"value\":\"" + val + "\"}")
                                .post("/api/stack/push")
                                .then()
                                .statusCode(200);
                    }
                    return null;
                });
            }
            for (Future<Void> f : pool.invokeAll(tasks)) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }

        int finalSize = given().get("/api/stack").then()
                .statusCode(200)
                .extract()
                .path("size");
        assertEquals(threads * opsPerThread, finalSize);
    }
}
