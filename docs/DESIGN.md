# Règles du jeu

Toute nouvelle fonction doit renforcer cette boucle, sinon elle n'entre pas :

> viser la faiblesse → faire chanceler → Encore → Grand Final → masque → nouveau double → nouvelles faiblesses accessibles

## Principes

- **Les PV sont ceux de Minecraft.** Le mod n'ajoute qu'une ressource, le Focus.
- **Rien n'est gratuit.** Un double se gagne, et le serveur vérifie toujours la possession.
- **Un objet = un rôle**, expliqué dans son infobulle.
- **Une Ombre et le double du même nom ne font qu'un** : même modèle 3D, mêmes affinités.
- **Une attaque ennemie à distance s'annonce** au sol et s'esquive.
- **Un refus ne coûte rien** et s'explique en une ligne au-dessus de la barre d'objets.

## Combat (`CombatEngine`)

| Règle | Valeur |
|---|---|
| Dégâts | puissance × (1 + 6 % par niveau au-delà de 1) × affinité |
| Affinités | faible ×1,5 ; résiste ×0,5 ; bloque ×0 |
| Critique | Physique seulement : 25 % de chance, ×1,5, fait chanceler |
| Chancelant | 6 s immobile, dégâts subis ×1,25 ; ne redonne pas d'Encore |
| Encore | 5 s ; coût ÷2, sans recharge, dégâts ×1,25 ; consommé au lancer |
| Grand Final | cibles chancelantes à 12 blocs, 22 + 1,5 × niveau ; interdit si un assaillant est debout |
| Portée | 18 blocs ; zone : 4,5 blocs autour de la cible |
| Focus | 40 + 3 par niveau au-delà de 1 ; +1 toutes les 1,5 s ; plein au gain de niveau |

Porter un double faible à l'élément d'une Ombre augmente aussi les dégâts de ses attaques annoncées (×1,5 ; résiste ×0,5 ; bloque ×0,15).

## Progression

- Niveau suivant : 30 + 20 × niveau. Maximum 30.
- XP : 8 par monstre, 30 par Ombre, 120 pour le Scoriélin, 150 pour un Bal réussi.
- Masque en double : un niveau pour ce double.

## Doubles

| Id | Nom | Faible | Résiste / bloque | Skills (niveau) | Source |
|---|---|---|---|---|---|
| `vesper` | Vesper | Glace | Ombre / – | Taillade 1, Flammèche 1, Ombrage 3, Nuit noire 8 | Masque vierge |
| `rimeling` | Givrelin | Feu | – / Glace | Morsure 1, Reprise 1, Éclat 3, Grand givre 6 | Nuit, surtout en région froide |
| `cinderbell` | Brasero | Glace | – / Feu | Flammèche 1, Taillade 1, Brasier 4, Ombrage 6 | Nuit, Nether |
| `slagling` | Scoriélin | Lumière | Feu, Glace / Ombre | Brasier 1, Grand givre 1, Nuit noire 4, Cataclysme 10 | Bal (acte 3) ou fusion Givrelin + Brasero |

Ordre voulu : Vesper a le feu, qui bat Givrelin. Givrelin a la glace, qui bat Brasero. Éclat (lumière) de Givrelin bat le Scoriélin.

## Direction artistique

Théâtre masqué : prune `#1B1430`, laiton `#E8B04A`, ivoire `#F4EBDD`, turquoise `#66F0D8`. Chaque créature porte un masque ivoire, avec une silhouette reconnaissable de loin et des yeux lumineux.

**Créations originales uniquement.** Ne pas reprendre de personnages, noms, logos, musiques ou écrans d'un jeu existant.
