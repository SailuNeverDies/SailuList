import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;
import com.android.apksig.KeyConfig;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import javax.swing.*;

/** Interactive signing process. Passwords never pass through Gradle. */
final class SailuListSigner {
    private static final String ALIAS = "sailulist";
    private static final Path DIR = Path.of(System.getProperty("user.home"), ".android", "SailuList");
    private static final Path STORE = DIR.resolve("sailulist-release.jks");
    private static final Path PIN = Path.of("androidApp", "sailulist-signing.sha256");

    private static void generate(char[] store, char[] key) throws Exception {
        if (Files.exists(PIN) || Files.exists(STORE)) throw new IOException("Refusing to replace a production identity.");
        Files.createDirectories(DIR);
        if (Files.isSymbolicLink(DIR)) throw new IOException("Unexpected signing directory.");
        Path temp = Files.createTempDirectory(DIR, "create-").resolve(STORE.getFileName());
        String tool = System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool";
        ProcessBuilder pb = new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", tool).toString(),
            "-genkeypair", "-storetype", "JKS", "-keystore", temp.toString(), "-alias", ALIAS,
            "-keyalg", "RSA", "-keysize", "4096", "-sigalg", "SHA256withRSA", "-validity", "18263",
            "-dname", "CN=SailuList Android Release", "-storepass:env", "SL_STORE", "-keypass:env", "SL_KEY");
        pb.environment().put("SL_STORE", new String(store));
        pb.environment().put("SL_KEY", new String(key));
        Process child = pb.redirectOutput(ProcessBuilder.Redirect.DISCARD)
                          .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        pb.environment().clear();
        if (child.waitFor() != 0) throw new IOException("Key generation failed.");
        Files.move(temp, STORE);
        Files.delete(temp.getParent());
    }

    private static void sign(Path input, Path output, PrivateKey key, X509Certificate cert) throws Exception {
        var signer = new ApkSigner.SignerConfig.Builder(ALIAS, new KeyConfig.Jca(key), List.of(cert)).build();
        new ApkSigner.Builder(List.of(signer)).setInputApk(input.toFile()).setOutputApk(output.toFile())
            .setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(true)
            .setV4SigningEnabled(false).build().sign();
        var verified = new ApkVerifier.Builder(output.toFile()).build().verify();
        if (!verified.isVerified() || !verified.getSignerCertificates().equals(List.of(cert))) {
            throw new SecurityException("Signature verification failed.");
        }
        System.out.println("Verified " + output);
    }

    private static String checkManifest(Path apk, String version, Path tools) throws Exception {
        String name = System.getProperty("os.name").startsWith("Windows") ? "aapt.exe" : "aapt";
        Process child = new ProcessBuilder(tools.resolve(name).toString(), "dump", "badging", apk.toString())
            .redirectErrorStream(true).start();
        String manifest = new String(child.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        String info = manifest.lines().findFirst().orElse("");
        if (child.waitFor()!=0 || !info.startsWith("package: name='com.sailulist.music' ") ||
                !info.contains("versionName='" + version + "'") || manifest.contains("application-debuggable")) {
            throw new SecurityException("Wrong package, version or debuggable input: " + apk);
        }
        return info;
    }

    public static void main(String[] args) throws Exception {
        boolean create = args[0].equals("initialize");
        if (create && (Files.exists(PIN) || Files.exists(STORE))) {
            throw new IOException("Identity already exists. Use signSailuList.");
        }
        if (!create && (!Files.isRegularFile(PIN) || !Files.isRegularFile(STORE))) {
            throw new IOException("Missing production identity. Restore backups before signing.");
        }
        Path release = Path.of(args[1]), optimized = Path.of(args[2]);
        if (!create && (!Files.isRegularFile(release) || !Files.isRegularFile(optimized))) throw new IOException("Missing unsigned APK.");
        if (!create && !checkManifest(release,args[3],Path.of(args[4])).equals(checkManifest(optimized,args[3],Path.of(args[4])))) {
            throw new SecurityException("Mismatched production variants.");
        }
        JPasswordField[] fields = new JPasswordField[create ? 4 : 2];
        String[] labels = {"Keystore password", "Key password", "Confirm keystore password", "Confirm key password"};
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.add(new JLabel(STORE.toString()));
        if (create) {
            panel.add(new JLabel("Create a 50-year signing key. Use two different passwords of 16+ characters."));
            panel.add(new JLabel("Save both in a password manager. Lost passwords cannot be reset."));
        }
        for (int i=0; i<fields.length; i++) {
            fields[i] = new JPasswordField(36);
            panel.add(new JLabel(labels[i]));
            panel.add(fields[i]);
        }
        JFrame owner = new JFrame();
        owner.setAlwaysOnTop(true);
        try {
            while (true) {
                int result = JOptionPane.showConfirmDialog(owner, panel,
                    create ? "SailuList | Create production identity" : "SailuList | Sign Android builds",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (result != JOptionPane.OK_OPTION) throw new IOException("Signing cancelled.");
                char[][] values = Arrays.stream(fields).map(JPasswordField::getPassword).toArray(char[][]::new);
                for (var f : fields) f.setText("");
                try {
                    if (create && (values[0].length<16 || values[1].length<16 ||
                        Arrays.equals(values[0],values[1]) || !Arrays.equals(values[0],values[2]) ||
                        !Arrays.equals(values[1],values[3]))) {
                        JOptionPane.showMessageDialog(owner,"Check length, separate passwords and confirmations.");
                        continue;
                    }
                    if (create) generate(values[0], values[1]);
                    KeyStore ks = KeyStore.getInstance("JKS");
                    PrivateKey key;
                    try (var input = Files.newInputStream(STORE)) {
                        ks.load(input, values[0]);
                        key = (PrivateKey)ks.getKey(ALIAS, values[1]);
                    } catch (IOException | UnrecoverableKeyException ex) {
                        if (create) throw new IOException("Cannot reopen the new keystore. Preserve it for recovery.");
                        JOptionPane.showMessageDialog(owner,"Cannot unlock the store or key. Check both passwords.");
                        continue;
                    }
                    var cert = (X509Certificate)ks.getCertificate(ALIAS);
                    cert.checkValidity();
                    String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(cert.getEncoded()));
                    if (create) Files.writeString(PIN, hash+"\n", StandardOpenOption.CREATE_NEW);
                    if (!Files.readString(PIN).trim().equals(hash)) throw new SecurityException("Signing identity mismatch.");
                    System.out.println("Certificate SHA-256 " + hash);
                    if (create) return;
                    Path out = Files.createDirectories(Path.of("dist", "production", args[3]));
                    if (Files.exists(out.resolve("SailuList-"+args[3]+"-release.apk")) ||
                        Files.exists(out.resolve("SailuList-"+args[3]+"-optimized.apk"))) {
                        out = Files.createTempDirectory(out, "rebuild-");
                    }
                    sign(release,out.resolve("SailuList-"+args[3]+"-release.apk"),key,cert);
                    sign(optimized,out.resolve("SailuList-"+args[3]+"-optimized.apk"),key,cert);
                    return;
                } finally {
                    for (char[] value : values) Arrays.fill(value, '\0');
                }
            }
        } finally {
            owner.dispose();
        }
    }
}
