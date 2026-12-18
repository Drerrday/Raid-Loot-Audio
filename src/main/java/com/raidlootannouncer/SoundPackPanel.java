package com.raidlootannouncer;

import java.awt.*;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;

final class SoundPackPanel extends JPanel {
  private final JButton choose = new JButton("Import sound pack…");
  private final JButton remove = new JButton("Remove pack");
  private final RaidLootAnnouncerConfig cfg;
  private final ConfigManager manager;
  private final SoundPack library;
  private SwingWorker<String, Void> pending;

  SoundPackPanel(RaidLootAnnouncerConfig cfg, ConfigManager manager, SoundPack library) {
    super(new GridLayout(0, 1, 0, 4));
    this.cfg = cfg;
    this.library = library;
    this.manager = manager;
    add(choose);
    add(remove);
    choose.addActionListener(e -> selectFolder());
    remove.addActionListener(
        e -> {
          manager.unsetConfiguration("raidlootannouncer", SoundPack.KEY);
          refresh();
        });
    refresh();
  }

  void refresh() {
    boolean installed = !cfg.soundPack().isBlank();
    choose.setEnabled(pending == null);
    choose.setText(
        pending != null
            ? "Checking WAV files…"
            : installed ? "Change sound pack…" : "Import sound pack…");
    remove.setEnabled(installed && pending == null);
    remove.setToolTipText("Keep your files and individual sound choices");
  }

  void shutdown() {
    if (pending != null) pending.cancel(true);
  }

  private void selectFolder() {
    String help =
        "Want to use any filenames? Choose Customize sounds instead.\n\n"
            + "For a full pack, put these five files in one folder.\n"
            + "Capitalization doesn’t matter. Both Split alerts share one file.\n\n"
            + SoundSelection.ORDINARY.file
            + "   —   Ordinary loot\n"
            + SoundSelection.MY_FFA.file
            + "   —   My FFA purple\n"
            + SoundSelection.TEAM_FFA.file
            + "   —   Teammate FFA purple\n"
            + SoundSelection.SPLIT.file
            + "   —   Both Split purples\n"
            + SoundSelection.MEGA.file
            + "   —   My mega-rare\n\n"
            + "Individual choices take priority. Reset them to hear the pack.";
    if (JOptionPane.showOptionDialog(
            this,
            help,
            "Import a five-file pack",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            new Object[] {"Choose folder…", "Cancel"},
            "Choose folder…")
        != 0) return;
    java.util.List<Filepath> selection =
        new Filepath.Chooser()
            .setIsOpen()
            .setAcceptsDirectories()
            .setDialogTitle("Choose a folder containing all five WAV files")
            .showDialog(this);
    if (selection == null || selection.isEmpty()) return;
    String previous = cfg.soundPack();
    pending =
        new SwingWorker<String, Void>() {
          @Override
          protected String doInBackground() throws Exception {
            return library.validate(selection.get(0));
          }

          @Override
          protected void done() {
            if (isCancelled()) return;
            try {
              String manifest = get();
              if (!previous.equals(cfg.soundPack())) {
                message("Settings changed. Please select the folder again.");
                return;
              }
              manager.setConfiguration("raidlootannouncer", SoundPack.KEY, manifest);
              message(
                  "Five sounds copied into the plugin folder.\n"
                      + "Individual sound choices still take priority.");
            } catch (ExecutionException error) {
              message(
                  error.getCause().getMessage()
                      + "\n\nRequired files in one folder:\n"
                      + String.join(
                          "\n",
                          java.util.Arrays.stream(SoundSelection.values())
                              .map(c -> c.file)
                              .toArray(String[]::new)));
            } catch (InterruptedException stop) {
              message("Import interrupted. Please try again.");
            } finally {
              pending = null;
              refresh();
            }
          }
        };
    refresh();
    pending.execute();
  }

  private void message(String text) {
    JOptionPane.showMessageDialog(
        this, text, "Raid Loot Announcer", JOptionPane.INFORMATION_MESSAGE);
  }
}
