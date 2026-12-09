import server.ApiServer;
import store.MerchStore;

import java.net.BindException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Main - starts the DKU Merch Store.
 *
 * Run from the project folder (run.bat / run.sh do this for you):
 *     java -cp out Main          -> http://localhost:8080
 *     java -cp out Main 9090     -> http://localhost:9090
 */
public class Main {

    public static void main(String[] args) throws Exception {
        int port = 8080;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        Path frontend = Path.of("frontend");
        if (!Files.isDirectory(frontend)) {
            System.out.println("Can't find the 'frontend' folder. Run this from the project folder (the one with run.bat).");
            return;
        }

        MerchStore store = new MerchStore();
        try {
            new ApiServer(store, frontend).start(port);
        } catch (BindException e) {
            System.out.println("Port " + port + " is already in use. Try: run.bat 9090");
            return;
        }

        System.out.println();
        System.out.println("  DKU Merch Store is running!");
        System.out.println("  Open  http://localhost:" + port);
        System.out.println("  Loaded " + store.catalog.getAllProducts().size() + " products in "
                + store.catalog.getCategories().size() + " categories.");
        System.out.println("  Press Ctrl+C to stop.");
        System.out.println();
    }
}
