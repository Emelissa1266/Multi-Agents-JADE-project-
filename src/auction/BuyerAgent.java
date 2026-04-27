package auction;

import jade.core.Agent;
import jade.core.behaviours.*;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.Locale;
import java.util.Random;

public class BuyerAgent extends Agent {

    // === Paramètres de l'acheteur ===
    private double budget;          // budget maximum de l'acheteur
    private double incrementMin;    // incrément minimum de surenchère
    private double incrementMax;    // incrément maximum de surenchère
    private boolean active = true;  // l'acheteur participe-t-il encore ?

    private Random random = new Random();

    @Override
    protected void setup() {
        // Arguments : budget, incrementMin, incrementMax
        Object[] args = getArguments();
        if (args != null && args.length >= 3) {
            budget       = Double.parseDouble(args[0].toString());
            incrementMin = Double.parseDouble(args[1].toString());
            incrementMax = Double.parseDouble(args[2].toString());
        } else {
            // Valeurs par défaut aléatoires
            budget       = 600 + random.nextInt(500);
            incrementMin = 10;
            incrementMax = 50;
        }

        System.out.println("[ACHETEUR " + getLocalName() + "] démarré"
            + " | Budget max : " + budget + " €"
            + " | Incrément : " + incrementMin + "-" + incrementMax + " €");

        addBehaviour(new BidBehaviour());
    }

    // ============================================================
    //  Comportement : écouter les CFP et répondre
    // ============================================================
    private class BidBehaviour extends CyclicBehaviour {

        @Override
        public void action() {
            // Écouter une demande de prix (CFP = Call For Proposals)
            MessageTemplate mtCFP = MessageTemplate.MatchPerformative(ACLMessage.CFP);
            ACLMessage cfp = receive(mtCFP);

            if (cfp != null) {
                handleCFP(cfp);
                return;
            }

            // Écouter la meilleure offre diffusée (INFORM)
            MessageTemplate mtInform = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
            ACLMessage inform = receive(mtInform);

            if (inform != null) {
                handleInform(inform);
                return;
            }

            // Écouter la décision finale (ACCEPT ou REJECT)
            MessageTemplate mtFinal = MessageTemplate.or(
                MessageTemplate.MatchPerformative(ACLMessage.ACCEPT_PROPOSAL),
                MessageTemplate.MatchPerformative(ACLMessage.REJECT_PROPOSAL)
            );
            ACLMessage finalMsg = receive(mtFinal);

            if (finalMsg != null) {
                handleFinalDecision(finalMsg);
                return;
            }

            block(300);
        }

        // --- Réponse à un CFP ---
        private void handleCFP(ACLMessage cfp) {
            String[] parts  = cfp.getContent().split(":");
            double askPrice = Double.parseDouble(parts[1]);
            String product  = parts[2];

            ACLMessage reply = cfp.createReply();

            if (!active) {
                // L'acheteur s'est retiré dans un round précédent
                reply.setPerformative(ACLMessage.REFUSE);
                reply.setContent("RETIRED");
                send(reply);
                return;
            }

            // Calculer l'offre : prix actuel + incrément aléatoire
            double increment = incrementMin + random.nextDouble() * (incrementMax - incrementMin);
            double myBid     = askPrice + increment;

            if (myBid > budget) {
                // Dépasse le budget → se retirer
                System.out.println("[ACHETEUR " + getLocalName() + "] "
                    + myBid + " € > budget (" + budget + " €) → ABANDON");
                active = false;
                reply.setPerformative(ACLMessage.REFUSE);
                reply.setContent("OVER_BUDGET");
            } else {
                String bidStr = String.format(Locale.US, "%.2f", myBid);
                System.out.println("[ACHETEUR " + getLocalName() + "] Offre : "
                    + bidStr + " € pour '" + product + "'");
                reply.setPerformative(ACLMessage.PROPOSE);
                reply.setContent("BID:" + bidStr);
            }

            send(reply);
        }

        // --- Réception de la meilleure offre diffusée ---
        private void handleInform(ACLMessage inform) {
            String[] parts     = inform.getContent().split(":");
            double highestBid  = Double.parseDouble(parts[1]);
            String topBidder   = parts[2];

            if (topBidder.equals(getLocalName())) {
                System.out.println("[ACHETEUR " + getLocalName() 
                    + "] Je mène l'enchère avec " + highestBid + " €");
            } else {
                System.out.println("[ACHETEUR " + getLocalName() 
                    + "] Meilleure offre : " + highestBid 
                    + " € par " + topBidder);
            }

            // Si même mon budget ne peut pas battre ça, se retirer
            if (highestBid >= budget) {
                System.out.println("[ACHETEUR " + getLocalName() 
                    + "] Meilleure offre dépasse mon budget. ABANDON.");
                active = false;
            }
        }

        // --- Décision finale ---
        private void handleFinalDecision(ACLMessage msg) {
            if (msg.getPerformative() == ACLMessage.ACCEPT_PROPOSAL) {
                String[] parts = msg.getContent().split(":");
                System.out.println("\n🏆 [ACHETEUR " + getLocalName() 
                    + "] J'AI GAGNÉ l'enchère !");
                System.out.println("   Produit : " + parts[2]);
                System.out.println("   Prix    : " + parts[1] + " €\n");
            } else {
                String content = msg.getContent();
                if (content.startsWith("LOST:")) {
                    String[] parts = content.split(":");
                    System.out.println("[ACHETEUR " + getLocalName() 
                        + "] Enchère perdue. Gagnant : " + parts[2] 
                        + " à " + parts[1] + " €");
                } else if (content.startsWith("NOSALE:")) {
                    System.out.println("[ACHETEUR " + getLocalName() 
                        + "] Pas de vente — le prix réserve n'a pas été atteint.");
                }
            }
            doDelete();
        }
    }

    @Override
    protected void takeDown() {
        System.out.println("[ACHETEUR " + getLocalName() + "] Agent terminé.");
    }
}
