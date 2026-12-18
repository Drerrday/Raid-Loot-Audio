package com.raidlootannouncer;

import com.raidlootannouncer.RewardEvent.Category;
import java.math.BigInteger;
import java.util.Arrays;

final class SessionStatistics {
  private long generation, count;
  private BigInteger gp = BigInteger.ZERO;
  private final long[] sounds = new long[3];

  synchronized long record(RewardEvent e, Category c) {
    count++;
    if (c == Category.ORDINARY && e.value.isPresent())
      gp = gp.add(BigInteger.valueOf(e.value.getAsLong()));
    return generation;
  }

  synchronized void played(long ticket, Category c) {
    if (ticket == generation) sounds[c.ordinal()]++;
  }

  synchronized void reset() {
    generation++;
    count = 0;
    gp = BigInteger.ZERO;
    Arrays.fill(sounds, 0);
  }

  synchronized String display() {
    return String.format(
        "<html>Rewards %,d<br>Ordinary %,d GP<br>Alerts played<br>Ordinary %,d · Purple %,d · Mega"
            + " %,d</html>",
        count, gp, sounds[0], sounds[1], sounds[2]);
  }
}
