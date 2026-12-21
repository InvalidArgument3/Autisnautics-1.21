import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/** Offline harness for tools/autis-updater/test_delta_patch.py. Not packaged in updater.jar. */
public class PatchTestHarness {
    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: apply|fallback ...");
            System.exit(2);
        }
        Updater.Progress progress = (done, total) -> { };
        Updater.Status status = text -> { };
        String mode = args[0];
        if (mode.equals("apply")) {
            Path patch = Paths.get(args[1]);
            Path gameDir = Paths.get(args[2]).toAbsolutePath().normalize();
            String latest = args[3];
            String expectedBase = args[4];
            Path dot = gameDir.resolve(".autis");
            Files.createDirectories(dot);
            try {
                Updater.applyPatch(patch, gameDir, dot, latest, expectedBase, progress, status);
                System.out.println("OK");
            } catch (Exception e) {
                System.out.println("ERROR: " + e.getMessage());
                System.exit(1);
            }
        } else if (mode.equals("fallback")) {
            String patchArg = args[1];
            Path patchSrc = patchArg.equals("-") ? null : Paths.get(patchArg).toAbsolutePath().normalize();
            Path fullSrc = Paths.get(args[2]).toAbsolutePath().normalize();
            Path gameDir = Paths.get(args[3]).toAbsolutePath().normalize();
            String latest = args[4];
            String base = args[5];
            Path dot = gameDir.resolve(".autis");
            Files.createDirectories(dot);
            Updater.Asset patch = patchSrc == null ? null
                    : new Updater.Asset("patch", "mem://patch", Files.size(patchSrc));
            Updater.Asset full = new Updater.Asset("full", "mem://full", Files.size(fullSrc));
            final Path pSrc = patchSrc;
            final Path fSrc = fullSrc;
            Updater.AssetFetcher fetcher = (asset, dest) -> {
                Files.createDirectories(dest.getParent());
                Path src = asset.name.equals("patch") ? pSrc : fSrc;
                Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
            };
            try {
                boolean usedPatch = Updater.applyWithFallback(gameDir, dot, latest, base, patch, full,
                        dot.resolve("tmp").resolve("patch.zip"), dot.resolve("tmp").resolve("full.zip"),
                        fetcher, progress, status);
                System.out.println(usedPatch ? "PATCH" : "FULL");
            } catch (Exception e) {
                System.out.println("ERROR: " + e.getMessage());
                System.exit(1);
            }
        } else {
            System.err.println("unknown mode " + mode);
            System.exit(2);
        }
    }
}
