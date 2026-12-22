export const groups = [
  ["Réservation", [
    ["hotel","Type d'hôtel"],["lead_time","Délai avant arrivée (jours)"],
    ["adults","Adultes"],["children","Enfants"],["babies","Bébés"],
    ["stays_in_week_nights","Nuits en semaine"],["stays_in_weekend_nights","Nuits de week-end"],
    ["reserved_room_type","Code de chambre"],["meal","Restauration"],
    ["adr","Prix moyen par nuit"],["deposit_type","Acompte"],["required_car_parking_spaces","Parking"]
  ]],
  ["Client & distribution", [
    ["country","Pays (code)"],["customer_type","Type de client"],["market_segment","Segment de marché"],
    ["distribution_channel","Canal de distribution"],["is_repeated_guest","Client fidèle"],
    ["previous_cancellations","Annulations précédentes"],["previous_bookings_not_canceled","Réservations maintenues"],
    ["agent","Agence (0 = aucune)"],["company","Entreprise (0 = aucune)"],["total_of_special_requests","Demandes spéciales"]
  ]],
  ["Calendrier & météo", [
    ["arrival_month","Mois d'arrivée"],["arrival_date_week_number","Semaine d'arrivée"],
    ["arrival_dayofweek","Jour (0 = lundi)"],["temp_max","Température maximale (°C)"],
    ["precip_sum","Précipitations (mm)"],["wind_mean","Vent moyen (km/h)"],["cloud_mean","Couverture nuageuse (%)"]
  ]]
];
export const numeric = new Set(["lead_time","adults","children","babies","stays_in_week_nights",
"stays_in_weekend_nights","adr","required_car_parking_spaces","is_repeated_guest","previous_cancellations",
"previous_bookings_not_canceled","agent","company","total_of_special_requests","arrival_month",
"arrival_date_week_number","arrival_dayofweek","temp_max","precip_sum","wind_mean","cloud_mean"]);
export const decimals = new Set(["adr","temp_max","precip_sum","wind_mean","cloud_mean"]);
const labels = {
  hotel: {"City Hotel":"Hôtel urbain","Resort Hotel":"Hôtel de villégiature"},
  meal: {BB:"BB – Petit-déjeuner", HB:"HB – Demi-pension", FB:"FB – Pension complète", SC:"SC – Sans repas", Undefined:"Non défini"},
  deposit_type: {"No Deposit":"Sans acompte","Non Refund":"Non remboursable","Refundable":"Remboursable"},
  is_repeated_guest: {0:"Non",1:"Oui"},
  arrival_dayofweek: {0:"Lundi",1:"Mardi",2:"Mercredi",3:"Jeudi",4:"Vendredi",5:"Samedi",6:"Dimanche"},
  customer_type: {"Transient":"Individuel","Transient-Party":"Individuel associé","Contract":"Contrat","Group":"Groupe"},
  market_segment: {"Online TA":"Agence en ligne","Offline TA/TO":"Agence / tour-opérateur","Direct":"Direct","Groups":"Groupes","Corporate":"Entreprise","Complementary":"Gratuit","Aviation":"Aviation","Undefined":"Non défini"}
};
export function optionLabel(key, value) {
  return labels[key]?.[value] ?? String(value);
}
export function validate(data, features) {
  const parsed = {};
  for (const key of features) {
    const value = data[key];
    if (value == null || String(value).trim() === "") throw new Error("Champ à compléter : " + key);
    if (numeric.has(key)) {
      const number = Number(value);
      if (!Number.isFinite(number) || (!decimals.has(key) && !Number.isInteger(number))) throw new Error("Valeur numérique invalide : " + key);
      if (key !== "temp_max" && number < 0) throw new Error("Valeur négative : " + key);
      if (key === "cloud_mean" && number > 100) throw new Error("Couverture nuageuse : 0 à 100 %.");
      parsed[key] = number;
    } else parsed[key] = String(value);
  }
  return parsed;
}
