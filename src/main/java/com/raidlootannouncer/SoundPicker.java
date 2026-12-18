package com.raidlootannouncer;

import java.awt.*;
import java.util.EnumMap;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;

final class SoundPicker extends JPanel {
  private final RaidLootAnnouncerConfig cfg;
  private final ConfigManager manager;
  private final AudioManager audio;
  private final EnumMap<SoundSlot, Row> rows = new EnumMap<>(SoundSlot.class);
  private final JLabel status = new JLabel(" ");
  private SwingWorker<String, Void> pending;
  private JDialog dialog;

  SoundPicker(RaidLootAnnouncerConfig cfg, ConfigManager manager, AudioManager audio) {
    super(new BorderLayout(0, 12));
    this.cfg = cfg;
    this.manager = manager;
    this.audio = audio;
    add(
        new JLabel(
            "<html><b>Choose a WAV for any alert. Any filename works.</b><br>Changes save"
                + " automatically. WAVs are copied locally.<br>Use 16-bit PCM WAV, up to 15"
                + " seconds and 10 MiB.</html>"),
        BorderLayout.NORTH);
    JPanel list = new JPanel(new GridLayout(0, 1, 0, 6));
    for (SoundSlot slot : SoundSlot.values()) {
      Row row = new Row(slot);
      rows.put(slot, row);
      list.add(row);
    }
    add(list, BorderLayout.CENTER);
    JPanel footer = new JPanel(new GridLayout(0, 1));
    footer.add(status);
    footer.add(new JLabel("Reset uses the current pack or default. Your files stay on disk."));
    footer.add(new JLabel("Master volume and mute apply to every sound."));
    add(footer, BorderLayout.SOUTH);
    refresh();
  }

  void open(Component parent) {
    status.setText(" ");
    refresh();
    JOptionPane pane =
        new JOptionPane(
            this,
            JOptionPane.PLAIN_MESSAGE,
            JOptionPane.DEFAULT_OPTION,
            null,
            new Object[] {"Done"},
            "Done");
    dialog = pane.createDialog(parent, "Customize sounds");
    try {
      dialog.setVisible(true);
    } finally {
      close();
    }
  }

  void close() {
    if (pending != null) {
      pending.cancel(true);
      pending = null;
    }
    if (dialog != null) {
      dialog.dispose();
      dialog = null;
    }
  }

  private final class Row extends JPanel {
    final SoundSlot slot;
    final JLabel source = new JLabel();
    final JButton select = new JButton("Choose…"),
        play = new JButton("Play"),
        reset = new JButton("Reset");

    Row(SoundSlot slot) {
      super(new FlowLayout(FlowLayout.LEFT, 5, 0));
      this.slot = slot;
      JLabel name = new JLabel(slot.label);
      name.setPreferredSize(new Dimension(138, 26));
      source.setPreferredSize(new Dimension(155, 26));
      add(name);
      add(source);
      add(select);
      add(play);
      add(reset);
      select.addActionListener(e -> browse(slot));
      play.addActionListener(
          e -> {
            if (!cfg.enabled() || cfg.mute() || Settings.gain(cfg) == 0) {
              status.setText("Enable alerts, unmute and raise the volume to preview.");
              return;
            }
            status.setText("Preview requested for " + slot.label);
            slot.play(audio, cfg, () -> {});
          });
      reset.addActionListener(
          e -> {
            manager.unsetConfiguration("raidlootannouncer", slot.key);
            status.setText("Reset " + slot.label);
            refresh();
          });
    }

    void update() {
      String path = slot.path(cfg);
      boolean custom = !slot.override.apply(cfg).isBlank();
      String title =
          path.isEmpty()
              ? "Default"
              : (custom ? "" : "Pack · ") + path.substring(path.lastIndexOf('/') + 1);
      source.putClientProperty("html.disable", Boolean.TRUE);
      source.setText(title);
      source.setToolTipText(path.isEmpty() ? "Built-in sound" : title);
      select.setEnabled(pending == null);
      reset.setEnabled(custom && pending == null);
      play.setEnabled(pending == null);
    }
  }

  private void refresh() {
    for (Row row : rows.values()) row.update();
  }

  private void browse(SoundSlot slot) {
    java.util.List<Filepath> selected =
        new Filepath.Chooser()
            .setIsOpen()
            .setAcceptsFiles()
            .setDialogTitle("Choose a WAV for " + slot.label)
            .addExtensionFilter("WAV audio (*.wav)", "wav")
            .showDialog(this);
    if (selected != null && !selected.isEmpty()) select(slot, selected.get(0));
  }

  void select(SoundSlot slot, Filepath file) {
    if (pending != null) return;
    String previous = slot.override.apply(cfg);
    status.setText("Checking WAV…");
    pending =
        new SwingWorker<String, Void>() {
          @Override
          protected String doInBackground() throws Exception {
            return audio.library.save(file);
          }

          @Override
          protected void done() {
            if (isCancelled() || pending != this) return;
            try {
              String path = get();
              if (!previous.equals(slot.override.apply(cfg))) {
                status.setText("Settings changed. Please choose the file again.");
                return;
              }
              manager.setConfiguration("raidlootannouncer", slot.key, path);
              status.setText("Saved " + slot.label + ". Click Play to listen.");
            } catch (ExecutionException bad) {
              status.setText(
                  "Couldn’t read that WAV. Check format, size and length. Previous sound kept.");
            } catch (InterruptedException stop) {
              status.setText("Selection interrupted. Please try again.");
            } finally {
              pending = null;
              refresh();
            }
          }
        };
    refresh();
    pending.execute();
  }
}
