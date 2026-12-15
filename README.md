# ledgerseam

Keep journals balanced through duplicate corrections.

Validate balanced multi-leg journal entries independently per currency, reject conflicting transaction IDs and deduplicate exact replays. Reversals reference one original posting and derive offsetting legs without accepting a replacement amount. All integer arithmetic detects overflow.

## Run the checks

Use JDK 21 and Maven 3.9. From the repository root run the same checks as CI.

```sh
bash verify.sh
```

## HTTP example

Start the local service with `mvn spring-boot:run`. In a second terminal run the following command.

```sh
curl -H "Content-Type: application/json" --data-binary @example.json http://localhost:8080/evaluate
```

The sample returns `accepted` equal to `2`.

## Executable example

[Source](src/main/java/dev/ranaut/Engine.java) · [Full test suite](src/test/java/dev/ranaut/EngineTest.java) · [Design decision](docs/design.md)

Check per-currency balance, duplicate transactions and reversals. Verify the resulting journal through the HTTP endpoint. The following example is the full contents of `src/test/java/dev/ranaut/EngineTest.java`.

```java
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
}
```

## Limits

The endpoint folds an ordered event history in memory. Monetary values are signed integer minor units. It does not execute payments or store customer data. Each original posting can be reversed once.

## Further work

Close accounting periods. See [contribution notes](CONTRIBUTING.md) and [license](LICENSE).
