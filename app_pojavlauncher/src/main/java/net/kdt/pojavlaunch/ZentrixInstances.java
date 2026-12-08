package net.kdt.pojavlaunch;

import android.app.AlertDialog;
import android.content.Context;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Zentrix Launcher: each version (profile) gets its own folder under games/ZentrixLauncher/instancias/<name>
 * with its own mods, resourcepacks, shaderpacks, saves and config, so switching version never mixes them.
 */
public final class ZentrixInstances {
    public static final String ROOT = "instancias";
    public static final String[] SUBDIRS = {"mods", "resourcepacks", "shaderpacks", "saves", "config"};

    private ZentrixInstances() {}

    public interface PickRequest { void pick(String mime); }

    public static String sanitize(String name) {
        String s = name == null ? "" : name.trim().replaceAll("[^A-Za-z0-9 ._-]", "_");
        s = s.replaceAll("\\s+", "_");
        return s.isEmpty() ? "version" : s;
    }

    /** Gives the profile its own folder if it has none yet (only meant for NEW profiles). */
    public static void assignFolder(MinecraftProfile p, String fallbackName) {
        if (p.gameDir != null && !p.gameDir.isEmpty()) { createFolders(Tools.getGameDirPath(p)); return; }
        String base = sanitize(p.name != null && !p.name.isEmpty() ? p.name : fallbackName);
        String dir = "./" + ROOT + "/" + base;
        int n = 2;
        while (isUsedByOther(dir, p)) dir = "./" + ROOT + "/" + base + "-" + (n++);
        p.gameDir = dir;
        createFolders(Tools.getGameDirPath(p));
    }

    private static boolean isUsedByOther(String dir, MinecraftProfile self) {
        if (LauncherProfiles.mainProfileJson == null || LauncherProfiles.mainProfileJson.profiles == null) return false;
        for (MinecraftProfile o : LauncherProfiles.mainProfileJson.profiles.values()) {
            if (o != self && dir.equalsIgnoreCase(o.gameDir)) return true;
        }
        return false;
    }

    public static void createFolders(File root) {
        try {
            for (String s : SUBDIRS) //noinspection ResultOfMethodCallIgnored
                new File(root, s).mkdirs();
        } catch (Throwable ignored) {}
    }

    private static void deleteRec(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRec(k);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }

    private static String fmtSize(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.US, "%.1f KB", b / 1024f);
        return String.format(Locale.US, "%.1f MB", b / 1048576f);
    }

    /** Small file manager for one version's folder. */
    public static final class Manager {
        private final Context ctx;
        private final File root;
        private final PickRequest pickRequest;
        private final String[] labels;
        private final ArrayAdapter<String> adapter;
        private final List<File> files = new ArrayList<>();
        private final List<String> rows = new ArrayList<>();
        private Spinner category;
        private Button addButton;
        private AlertDialog dialog;

        public Manager(Context ctx, File root, PickRequest pickRequest) {
            this.ctx = ctx;
            this.root = root;
            this.pickRequest = pickRequest;
            this.labels = new String[]{
                    ctx.getString(R.string.zentrix_inst_mods), ctx.getString(R.string.zentrix_inst_resourcepacks),
                    ctx.getString(R.string.zentrix_inst_shaders), ctx.getString(R.string.zentrix_inst_saves),
                    ctx.getString(R.string.zentrix_inst_config)};
            this.adapter = new ArrayAdapter<>(ctx, android.R.layout.simple_list_item_1, rows);
        }

        private File currentDir() { return new File(root, SUBDIRS[Math.max(0, category.getSelectedItemPosition())]); }

        public void show() {
            createFolders(root);
            LinearLayout box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * ctx.getResources().getDisplayMetrics().density);
            box.setPadding(pad, pad, pad, 0);

            TextView path = new TextView(ctx);
            path.setText(ctx.getString(R.string.zentrix_inst_folder, root.getAbsolutePath()));
            path.setTextSize(12);
            box.addView(path);

            category = new Spinner(ctx);
            category.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, labels));
            box.addView(category);

            addButton = new Button(ctx);
            addButton.setText(R.string.zentrix_inst_add);
            addButton.setOnClickListener(v -> pickRequest.pick("*/*"));
            box.addView(addButton);

            ListView list = new ListView(ctx);
            list.setAdapter(adapter);
            box.addView(list, new LinearLayout.LayoutParams(-1, (int) (260 * ctx.getResources().getDisplayMetrics().density)));
            list.setOnItemLongClickListener((p, v, pos, id) -> {
                File f = files.get(pos);
                if (!f.exists()) return true;
                new AlertDialog.Builder(ctx)
                        .setMessage(ctx.getString(R.string.zentrix_inst_delete_q, f.getName()))
                        .setPositiveButton(R.string.global_delete, (d, w) -> {
                            net.kdt.pojavlaunch.PojavApplication.sExecutorService.execute(() -> {
                                deleteRec(f);
                                refreshOnUi();
                            });
                        })
                        .setNegativeButton(android.R.string.cancel, null).show();
                return true;
            });
            category.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> a, View v, int p, long id) {
                    addButton.setEnabled(!"saves".equals(SUBDIRS[p]));
                    refresh();
                }
                @Override public void onNothingSelected(AdapterView<?> a) {}
            });

            dialog = new AlertDialog.Builder(ctx)
                    .setTitle(R.string.zentrix_inst_title)
                    .setView(box)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        }

        private void refreshOnUi() {
            if (category != null) category.post(this::refresh);
        }

        private void refresh() {
            files.clear(); rows.clear();
            File[] arr = currentDir().listFiles();
            if (arr != null) {
                Arrays.sort(arr, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                Collections.addAll(files, arr);
            }
            for (File f : files) rows.add(f.isDirectory() ? "📁 " + f.getName() : f.getName() + "  (" + fmtSize(f.length()) + ")");
            if (rows.isEmpty()) rows.add(ctx.getString(R.string.zentrix_inst_empty));
            adapter.notifyDataSetChanged();
            // the placeholder row must not map to a file
            if (files.isEmpty()) files.add(new File(currentDir(), "\u0000"));
        }

        /** Copies the picked files into the folder of the selected category. */
        public void addFiles(List<Uri> uris) {
            if (uris == null || uris.isEmpty() || category == null) return;
            final File dest = currentDir();
            net.kdt.pojavlaunch.PojavApplication.sExecutorService.execute(() -> {
                int ok = 0;
                //noinspection ResultOfMethodCallIgnored
                dest.mkdirs();
                for (Uri u : uris) {
                    String name = null;
                    try (android.database.Cursor c = ctx.getContentResolver().query(u, null, null, null, null)) {
                        if (c != null && c.moveToFirst()) name = c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
                    } catch (Throwable ignored) {}
                    if (name == null || name.isEmpty()) name = "archivo_" + System.currentTimeMillis();
                    name = name.replace('/', '_');
                    try (InputStream in = ctx.getContentResolver().openInputStream(u);
                         OutputStream out = new java.io.FileOutputStream(new File(dest, name))) {
                        byte[] buf = new byte[32768];
                        int r;
                        while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                        ok++;
                    } catch (Throwable ignored) {}
                }
                final int done = ok;
                if (category != null) category.post(() -> {
                    Toast.makeText(ctx, ctx.getString(R.string.zentrix_inst_added, done), Toast.LENGTH_SHORT).show();
                    refresh();
                });
            });
        }
    }
}
