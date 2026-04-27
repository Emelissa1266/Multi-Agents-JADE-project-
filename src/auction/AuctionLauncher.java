package auction;

import jade.core.Runtime;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;

/**
 * Lanceur principal de l'enchère multi-agents.
 *
 * Architecture :
 *   - 1 Main Container  → SellerAgent
 *   - 1 Container fils  → BuyerAgent1, BuyerAgent2, BuyerAgent3
 *
 * Usage : java auction.AuctionLauncher
 */
public class AuctionLauncher {

    public static void main(String[] args) throws Exception {

        Runtime rt = Runtime.instance();
        rt.setCloseVM(true);  // fermer la JVM quand tous les conteneurs sont détruits

        // ========================================================
        // 1. MAIN CONTAINER (contient le DF, AMS, et le vendeur)
        // ========================================================
        Profile mainProfile = new ProfileImpl();
        mainProfile.setParameter(Profile.MAIN_HOST, "localhost");
        mainProfile.setParameter(Profile.MAIN_PORT, "1099");
        mainProfile.setParameter(Profile.GUI, "true");    // activer l'interface JADE

        ContainerController mainContainer = rt.createMainContainer(mainProfile);
        System.out.println("✔ Main Container démarré");

        // Créer le SellerAgent dans le main container
        // Arguments : noms des acheteurs (séparés par des virgules dans le code)
        AgentController seller = mainContainer.createNewAgent(
            "Vendeur",
            "auction.SellerAgent",
            new Object[]{"Acheteur1", "Acheteur2", "Acheteur3"}
        );

        // ========================================================
        // 2. CONTAINER FILS (acheteurs — simule un autre nœud)
        // ========================================================
        Profile buyerProfile = new ProfileImpl();
        buyerProfile.setParameter(Profile.MAIN_HOST, "localhost");
        buyerProfile.setParameter(Profile.MAIN_PORT, "1099");
        buyerProfile.setParameter(Profile.CONTAINER_NAME, "BuyersContainer");

        ContainerController buyersContainer = rt.createAgentContainer(buyerProfile);
        System.out.println("✔ BuyersContainer démarré");

        // Acheteur 1 : budget 750€, incrément 15-40€
        AgentController buyer1 = buyersContainer.createNewAgent(
            "Acheteur1",
            "auction.BuyerAgent",
            new Object[]{"750", "15", "40"}
        );

        // Acheteur 2 : budget 900€, incrément 20-60€
        AgentController buyer2 = buyersContainer.createNewAgent(
            "Acheteur2",
            "auction.BuyerAgent",
            new Object[]{"900", "20", "60"}
        );

        // Acheteur 3 : budget 650€, incrément 10-30€
        AgentController buyer3 = buyersContainer.createNewAgent(
            "Acheteur3",
            "auction.BuyerAgent",
            new Object[]{"650", "10", "30"}
        );

        // ========================================================
        // 3. DÉMARRAGE — acheteurs d'abord, vendeur ensuite
        // ========================================================
        Thread.sleep(500);
        buyer1.start();
        buyer2.start();
        buyer3.start();

        Thread.sleep(1000); // laisser les acheteurs s'initialiser
        seller.start();

        System.out.println("\n✔ Tous les agents sont démarrés — enchère en cours...\n");
    }
}
