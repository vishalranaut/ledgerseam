package dev.ranaut;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EngineTest {
  @Autowired MockMvc mvc;
  @Autowired Engine engine;

  @Test
  void endpoint() throws Exception {
    mvc.perform(
            post("/evaluate")
                .contentType("application/json")
                .content(
                    "[{\"id\":\"sale\",\"legs\":[{\"account\":\"cash\",\"currency\":\"INR\",\"amount\":400},{\"account\":\"sales\",\"currency\":\"INR\",\"amount\":-400}]},{\"id\":\"void\",\"reversal\":\"sale\"}]"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accepted").value(2));
    mvc.perform(post("/evaluate").contentType("application/json").content("[null]"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void invariants() {
    var a = new Engine.Leg("cash", "INR", 150);
    var b = new Engine.Leg("sales", "INR", -150);
    var e = new Engine.Entry("e", null, List.of(a, b));
    var u = new Engine.Entry("u", "e", null);
    assertEquals(0L, engine.evaluate(List.of(e, e, u)).balances().get("cash").get("INR"));
    assertThrows(
        IllegalArgumentException.class,
        () -> engine.evaluate(List.of(e, u, new Engine.Entry("u2", "e", null))));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            engine.evaluate(
                List.of(
                    new Engine.Entry("bad", null, List.of(a, new Engine.Leg("x", "USD", -150))))));
  }

  @Test
  void reverseEveryCurrencyExactlyOnce() {
    var legs = List.of(
        new Engine.Leg("a", "INR", 20), new Engine.Leg("b", "INR", -20),
        new Engine.Leg("a", "USD", -9), new Engine.Leg("b", "USD", 9));
    var original = new Engine.Entry("sale", null, legs);
    var undo = new Engine.Entry("refund", "sale", null);
    var result = engine.evaluate(List.of(original, undo, original, undo));
    assertEquals(2, result.accepted());
    assertEquals(Map.of("INR", 0L, "USD", 0L), result.balances().get("a"));
    assertEquals(result.balances().get("a"), result.balances().get("b"));
  }
}
