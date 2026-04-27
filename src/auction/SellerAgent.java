package auction;

import jade.core.Agent;
import jade.core.behaviours.*;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.core.AID;

import java.util.*;

public class SellerAgent extends Agent {

    // === Paramètres de l'enchère ===
    private String productName    = "Laptop Gaming";
    private double startingPrice  = 500.0;   // prix d'ouverture
    private double reservePrice   = 700.0;   // prix de réserve (secret)
    private double currentPrice;
    private double highestBid;
    private AID    highestBidder;

    private List<AID> buyers = new ArrayList<>();
    private int  roundNumber = 0;
    private long auctionDurationMs = 60_000; // 60 secondes max
    private long startTime;

    @Override
    protected void setup() {
        System.out.println("\n========================================");
        System.out.println("  VENDEUR [" + getLocalName() + "] démarré");
        System.out.println("  Produit      : " + productName);
        System.out.println("  Prix départ  : " + startingPrice + " €");
        System.out.println("  Prix réserve : [SECRET]");
        System.out.println("========================================\n");

        currentPrice = startingPrice;
        highestBid   = startingPrice;
        startTime    = 0; // sera initialisé au 1er round

        // Enregistrer les acheteurs passés en arguments
        Object[] args = getArguments();
        if (args != null) {
            for (Object arg : args) {
                String buyerName = arg.toString().trim();
                if (!buyerName.isEmpty()) {
                    buyers.add(new AID(buyerName, AID.ISLOCALNAME));
                    System.out.println("→ Acheteur enregistré : " + buyerName);
                }
            }
        }

        if (buyers.isEmpty()) {
            System.out.println("[ERREUR] Aucun acheteur fourni. Arrêt.");
            doDelete();
            return;
        }

        // Lancer l'enchère après 1 seconde
        addBehaviour(new WakerBehaviour(this, 1000) {
            @Override
            protected void onWake() {
                addBehaviour(new AuctionBehaviour());
            }
        });
    }

    // ============================================================
    //  Comportement principal : orchestre les rounds d'enchère
    // ============================================================
    private class AuctionBehaviour extends Behaviour {
        private int state = 0;   // machine à états
        private int responsesReceived = 0;
        private int noOfferCount      = 0;
        private boolean auctionOver   = false;

        @Override
        public void action() {
            switch (state) {

                // --- ÉTAT 0 : Annoncer le prix courant aux acheteurs ---
                case 0:
                    roundNumber++;
                    if (roundNumber == 1) startTime = System.currentTimeMillis(); // démarrer le timer ici
                    noOfferCount = 0;
                    responsesReceived = 0;

                    System.out.println("\n--- ROUND " + roundNumber + " ---");
                    System.out.println("[VENDEUR] Prix actuel : " + currentPrice + " €");

                    ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
                    cfp.setContent("CFP:" + currentPrice + ":" + productName);
                    for (AID buyer : buyers) cfp.addReceiver(buyer);
                    send(cfp);

                    state = 1;
                    break;

                // --- ÉTAT 1 : Collecter les offres des acheteurs ---
                case 1:
                    MessageTemplate mt = MessageTemplate.or(
                        MessageTemplate.MatchPerformative(ACLMessage.PROPOSE),
                        MessageTemplate.MatchPerformative(ACLMessage.REFUSE)
                    );
                    ACLMessage reply = receive(mt);

                    if (reply != null) {
                        responsesReceived++;

                        if (reply.getPerformative() == ACLMessage.PROPOSE) {
                            double bid = Double.parseDouble(reply.getContent().replace("BID:", ""));
                            System.out.println("[VENDEUR] Offre reçue de " 
                                + reply.getSender().getLocalName() + " : " + bid + " €");

                            if (bid > highestBid) {
                                highestBid    = bid;
                                highestBidder = reply.getSender();
                            }
                        } else {
                            noOfferCount++;
                            System.out.println("[VENDEUR] " 
                                + reply.getSender().getLocalName() + " → pas d'offre");
                        }

                        // Tous les acheteurs ont répondu
                        if (responsesReceived == buyers.size()) {
                            state = 2;
                        }
                    } else {
                        // Vérifier timeout global
                        if (System.currentTimeMillis() - startTime > auctionDurationMs) {
                            System.out.println("[VENDEUR] Temps écoulé !");
                            auctionOver = true;
                            state = 3;
                        } else {
                            block(500);
                        }
                    }
                    break;

                // --- ÉTAT 2 : Évaluer les offres et décider de continuer ---
                case 2:
                    // Tous ont refusé → fin
                    if (noOfferCount == buyers.size()) {
                        System.out.println("[VENDEUR] Aucun acheteur n'a fait d'offre. Enchère terminée.");
                        auctionOver = true;
                        state = 3;
                        break;
                    }

                    // Diffuser la meilleure offre
                    ACLMessage inform = new ACLMessage(ACLMessage.INFORM);
                    inform.setContent("HIGHEST:" + highestBid + ":" 
                        + highestBidder.getLocalName());
                    for (AID buyer : buyers) inform.addReceiver(buyer);
                    send(inform);
                    System.out.println("[VENDEUR] Meilleure offre diffusée : " 
                        + highestBid + " € par " + highestBidder.getLocalName());

                    // Prochain prix de base = meilleure offre
                    currentPrice = highestBid;

                    // Temps écoulé ?
                    if (System.currentTimeMillis() - startTime > auctionDurationMs) {
                        System.out.println("[VENDEUR] Temps écoulé — clôture !");
                        auctionOver = true;
                        state = 3;
                    } else {
                        state = 0; // nouveau round
                    }
                    break;

                // --- ÉTAT 3 : Clôture de l'enchère ---
                case 3:
                    concludeAuction();
                    auctionOver = true;
                    break;
            }
        }

        @Override
        public boolean done() {
            return auctionOver;
        }
    }

    // ============================================================
    //  Conclusion : vérifier le prix de réserve et notifier
    // ============================================================
    private void concludeAuction() {
        System.out.println("\n========================================");
        System.out.println("       CLÔTURE DE L'ENCHÈRE");
        System.out.println("  Produit       : " + productName);
        System.out.println("  Prix réserve  : " + reservePrice + " €  [RÉVÉLÉ]");
        System.out.println("  Meilleure offre: " + highestBid + " €");

        if (highestBidder != null && highestBid >= reservePrice) {
            System.out.println("  RÉSULTAT      : VENDU à " 
                + highestBidder.getLocalName() + " pour " + highestBid + " €");
            System.out.println("========================================\n");

            // Notifier le gagnant
            ACLMessage win = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
            win.addReceiver(highestBidder);
            win.setContent("WON:" + highestBid + ":" + productName);
            send(win);

            // Notifier les perdants
            for (AID buyer : buyers) {
                if (!buyer.equals(highestBidder)) {
                    ACLMessage lose = new ACLMessage(ACLMessage.REJECT_PROPOSAL);
                    lose.addReceiver(buyer);
                    lose.setContent("LOST:" + highestBid + ":" + highestBidder.getLocalName());
                    send(lose);
                }
            }
        } else {
            System.out.println("  RÉSULTAT      : NON VENDU (offre < prix réserve)");
            System.out.println("========================================\n");

            // Notifier tous les acheteurs
            ACLMessage noSale = new ACLMessage(ACLMessage.REJECT_PROPOSAL);
            noSale.setContent("NOSALE:" + productName);
            for (AID buyer : buyers) noSale.addReceiver(buyer);
            send(noSale);
        }

        doDelete();
    }

    @Override
    protected void takeDown() {
        System.out.println("[VENDEUR " + getLocalName() + "] Agent terminé.");
    }
}
