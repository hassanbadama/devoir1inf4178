package com.dev;

//import com.google.ortools.sat.*;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        System.out.println("Hello world!");


         CpModel model = new CpModel();

        // --- Définition des salles ---
        String[] salles = {
            "A1001","A1002","AI","A250","A135","A502","A350",
            "S006","S008","AIII","S005","S003","R110","E203","R101","R108"
        };

        // --- Définition des jours et périodes ---
        String[] jours = {"Lundi","Mardi","Mercredi","Jeudi","Vendredi","Samedi"};
        int[] periodes = {1,2,3,4,5}; // 1 = 7h-9h55, 2 = 10h05-12h55, etc.
        int[] poids = {1,2,3,4,5}; // poids pour maximiser cours avant midi

        // --- Définition des cours --- (exemple simplifié, tu peux ajouter tous les autres)
        String[] cours = {
            "INF111","INF121","INF131","MAT131","FBL111","INF141","PPE111",
            "INF112","INF122","INFO132","INFO142","MAT112","INFO152"
        };

        // --- Création des variables x[cours][salle][periode][jour] ---
        IntVar[][][][] x = new IntVar[cours.length][salles.length][periodes.length][jours.length];
        for (int ci = 0; ci < cours.length; ci++) {
            for (int ri = 0; ri < salles.length; ri++) {
                for (int pi = 0; pi < periodes.length; pi++) {
                    for (int di = 0; di < jours.length; di++) {
                        x[ci][ri][pi][di] = model.newBoolVar(
                            cours[ci] + "_" + salles[ri] + "_p" + periodes[pi] + "_" + jours[di]);
                    }
                }
            }
        }

        // --- Contrainte 1 : une classe par période ---
        for (int ci = 0; ci < cours.length; ci++) {
            for (int pi = 0; pi < periodes.length; pi++) {
                for (int di = 0; di < jours.length; di++) {
                    IntVar[] vars = new IntVar[salles.length];
                    for (int ri = 0; ri < salles.length; ri++) vars[ri] = x[ci][ri][pi][di];
                    model.addLessOrEqual(LinearExpr.sum(vars), 1);
                }
            }
        }

        // --- Contrainte 2 : une salle par période ---
        for (int ri = 0; ri < salles.length; ri++) {
            for (int pi = 0; pi < periodes.length; pi++) {
                for (int di = 0; di < jours.length; di++) {
                    IntVar[] vars = new IntVar[cours.length];
                    for (int ci = 0; ci < cours.length; ci++) vars[ci] = x[ci][ri][pi][di];
                    model.addLessOrEqual(LinearExpr.sum(vars), 1);
                }
            }
        }

        // --- Contrainte 3 : chaque cours exactement une fois par semaine ---
        for (int ci = 0; ci < cours.length; ci++) {
            IntVar[] vars = new IntVar[salles.length * periodes.length * jours.length];
            int index = 0;
            for (int ri = 0; ri < salles.length; ri++) {
                for (int pi = 0; pi < periodes.length; pi++) {
                    for (int di = 0; di < jours.length; di++) {
                        vars[index++] = x[ci][ri][pi][di];
                    }
                }
            }
            model.addEquality(LinearExpr.sum(vars), 1);
        }

        // --- Objectif : maximiser les cours avant midi ---
        LinearExpr.Builder obj = LinearExpr.newBuilder();
        for (int ci = 0; ci < cours.length; ci++) {
            for (int ri = 0; ri < salles.length; ri++) {
                for (int pi = 0; pi < periodes.length; pi++) {
                    for (int di = 0; di < jours.length; di++) {
                        obj.addTerm(x[ci][ri][pi][di], poids[pi]);
                    }
                }
            }
        }
        model.maximize(obj);

        // --- Résolution ---
        CpSolver solver = new CpSolver();
        CpSolverStatus status = solver.solve(model);

        if (status == CpSolverStatus.OPTIMAL || status == CpSolverStatus.FEASIBLE) {
            System.out.println("=== Emploi du temps généré ===");
            for (int ci = 0; ci < cours.length; ci++) {
                for (int ri = 0; ri < salles.length; ri++) {
                    for (int pi = 0; pi < periodes.length; pi++) {
                        for (int di = 0; di < jours.length; di++) {
                            if (solver.value(x[ci][ri][pi][di]) == 1) {
                                System.out.println("Cours " + cours[ci] + 
                                    " dans salle " + salles[ri] + 
                                    " le " + jours[di] + 
                                    " période " + periodes[pi]);
                            }
                        }
                    }
                }
            }
        } else {
            System.out.println("Aucune solution trouvée.");
        }

    }
}