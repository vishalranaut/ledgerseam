package dev.ranaut;

import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@SpringBootApplication
@RestController
public class Engine {
  public static void main(String[] args) {
    SpringApplication.run(Engine.class, args);
  }

  @ExceptionHandler({IllegalArgumentException.class, ArithmeticException.class})
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public Map<String, String> invalid() {
    return Map.of("error", "Invalid request");
  }

  public record Leg(String account, String currency, long amount) {}

  public record Entry(String id, String reversal, List<Leg> legs) {}

  public record Report(int accepted, Map<String, Map<String, Long>> balances) {}

  private static void require(boolean ok) {
    if (!ok) throw new IllegalArgumentException();
  }

  @PostMapping("/evaluate")
  public Report evaluate(@RequestBody List<Entry> rows) {
    Map<String, Entry> log = new HashMap<>();
    Set<String> reversed = new HashSet<>();
    Map<String, Map<String, Long>> accounts = new TreeMap<>();
    for (var r : rows) {
      require(r != null && r.id != null && !r.id.isBlank());
      Entry existing = log.get(r.id);
      if (existing != null) {
        require(existing.equals(r));
        continue;
      }
      var legs = r.legs;
      boolean undo = r.reversal != null;
      if (undo) {
        Entry source = log.get(r.reversal);
        require(
            (legs == null || legs.isEmpty())
                && source != null
                && source.reversal == null
                && reversed.add(r.reversal));
        legs = source.legs;
      }
      require(legs != null && legs.size() >= 2);
      var totals = new HashMap<String, Long>();
      for (var l : legs) {
        require(
            l != null
                && l.account != null
                && !l.account.isBlank()
                && l.currency != null
                && l.currency.matches("[A-Z]{3}")
                && l.amount != 0);
        long v = undo ? Math.negateExact(l.amount) : l.amount;
        totals.merge(l.currency, v, Math::addExact);
        accounts
            .computeIfAbsent(l.account, k -> new TreeMap<>())
            .merge(l.currency, v, Math::addExact);
      }
      require(totals.values().stream().allMatch(x -> x == 0L));
      log.put(r.id, r);
    }
    return new Report(log.size(), accounts);
  }
}
