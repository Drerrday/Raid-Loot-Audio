package com.raidlootannouncer;

import java.util.Set;

public enum Raid {
  COX(
      20997,
      Set.of(21034, 21079, 21000, 21012, 21015, 21018, 21021, 21024, 13652, 21003, 21043, 20997)),
  TOB(22486, Set.of(22477, 22326, 22327, 22328, 22324, 22481, 22486)),
  TOA(27277, Set.of(25975, 26219, 25985, 27226, 27229, 27232, 27277)),
  TFA(34717, Set.of(34719, 34727, 34679, 34681, 34717));
  final int mega;
  final Set<Integer> uniques;

  Raid(int mega, Set<Integer> uniques) {
    this.mega = mega;
    this.uniques = uniques;
  }

  static int base(int id) {
    switch (id) {
      case 22325:
      case 25736:
      case 25738:
      case 25739:
      case 25741:
        return 22486;
      case 22323:
        return 22481;
      case 27275:
        return 27277;
      case 34715:
        return 34717;
      case 34725:
        return 34727;
      default:
        return id;
    }
  }
}
