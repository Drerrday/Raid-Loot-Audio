package com.raidlootannouncer;

import com.raidlootannouncer.RewardEvent.Category;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import javax.swing.*;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.PluginPanel;

final class RaidLootAnnouncerPanel extends PluginPanel {
  private final Timer timer;
  private final SoundPackPanel pack;
  private final SoundPicker picker;

  RaidLootAnnouncerPanel(
      SessionStatistics stats,
      AudioManager audio,
      Consumer<Category> preview,
      Consumer<TeamMode> teamPreview,
      RaidLootAnnouncerConfig cfg,
      ConfigManager manager) {
    setLayout(new net.runelite.client.ui.DynamicGridLayout(0, 1, 0, 6));
    add(new JLabel("Raid Loot Announcer"));
    picker = new SoundPicker(cfg, manager, audio);
    JButton customize = new JButton("Customize sounds…");
    customize.addActionListener(e -> picker.open(this));
    add(customize);
    add(new JLabel("Any WAV filename works here."));
    pack = new SoundPackPanel(cfg, manager, audio.library);
    add(pack);
    java.util.List<Runnable> refresh = new java.util.ArrayList<>();
    addVolume("Master volume", "volume", cfg::volume, manager, refresh);
    for (Category c : Category.values()) {
      JButton test =
          new JButton(
              c == Category.PURPLE
                  ? "Test my purple"
                  : "Test " + c.name().toLowerCase(java.util.Locale.ROOT));
      test.addActionListener(e -> preview.accept(c));
      add(test);
    }
    JComboBox<TeamMode> agreement = new JComboBox<>(TeamMode.values());
    agreement.setSelectedItem(cfg.teamMode());
    agreement.addActionListener(
        e -> {
          if (agreement.getSelectedItem() != cfg.teamMode())
            manager.setConfiguration("raidlootannouncer", "teamMode", agreement.getSelectedItem());
        });
    refresh.add(
        () -> {
          if (!agreement.isPopupVisible()) agreement.setSelectedItem(cfg.teamMode());
        });
    add(new JLabel("Loot mode (Off mutes teammates)"));
    add(agreement);
    JPanel tests = new JPanel(new GridLayout(1, 2));
    for (TeamMode mode : new TeamMode[] {TeamMode.FFA, TeamMode.SPLIT}) {
      JButton test = new JButton("Test " + mode);
      test.addActionListener(e -> teamPreview.accept(mode));
      tests.add(test);
    }
    add(new JLabel("Test teammate purple"));
    add(tests);
    JLabel label = new JLabel(stats.display());
    add(label);
    JButton reset = new JButton("Reset session statistics");
    reset.addActionListener(
        e -> {
          stats.reset();
          label.setText(stats.display());
        });
    add(reset);
    timer =
        new Timer(
            750,
            e -> {
              label.setText(stats.display());
              pack.refresh();
              refresh.forEach(Runnable::run);
            });
  }

  @Override
  public void onActivate() {
    pack.refresh();
    timer.start();
  }

  @Override
  public void onDeactivate() {
    timer.stop();
  }

  void shutdown() {
    timer.stop();
    picker.close();
    pack.shutdown();
  }

  private void addVolume(
      String name,
      String key,
      IntSupplier value,
      ConfigManager manager,
      java.util.List<Runnable> refresh) {
    JPanel row = new JPanel(new BorderLayout());
    JLabel label = new JLabel();
    JSlider slider = new JSlider(0, 100);
    Runnable sync =
        () -> {
          if (!slider.getValueIsAdjusting()) {
            slider.setValue(value.getAsInt());
            label.setText(name + " " + slider.getValue() + "%");
          }
        };
    sync.run();
    slider.addChangeListener(
        e -> {
          label.setText(name + " " + slider.getValue() + "%");
          if (!slider.getValueIsAdjusting() && slider.getValue() != value.getAsInt())
            manager.setConfiguration("raidlootannouncer", key, slider.getValue());
        });
    refresh.add(sync);
    row.add(label, BorderLayout.NORTH);
    row.add(slider);
    add(row);
  }

  static BufferedImage icon() {
    BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = icon.createGraphics();
    g.setColor(new Color(0xb38aff));
    g.fillRoundRect(0, 3, 11, 11, 4, 4);
    g.setColor(new Color(0x342143));
    g.fillRect(0, 7, 11, 2);
    g.setColor(new Color(0xffdc79));
    g.fillRect(4, 6, 3, 4);
    g.drawArc(9, 3, 6, 10, -60, 120);
    g.dispose();
    return icon;
  }
}
