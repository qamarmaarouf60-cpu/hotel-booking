import React, {useState, useEffect} from "react";
import { createRoot } from "react-dom/client";
import { api, login, clearSession, list, image } from "./api.js";
import { groups, numeric, decimals, optionLabel, validate } from "./schema.js";
import "./styles.css";

const h = React.createElement;
const div = (props, ...children) => h("div", props, ...children);
const cls = className => ({className});
const fmt = n => Number(n).toLocaleString("fr-FR");
const pct = n => (100 * Number(n)).toFixed(2).replace(".", ",") + " %";
const probability = n => Number(n).toFixed(2).replace(".", ",") + " %";
const statusLabel = s => ({pending:"En attente",confirmed:"Confirmée",canceled:"Annulée",completed:"Terminée"}[s] || s);
const riskLabel = s => ({low:"Faible",medium:"Moyen",high:"Élevé"}[s] || "Non prédit");
const errorText = e => e?.name === "TimeoutError" ? "Le serveur met trop de temps à répondre." : (e?.message === "Failed to fetch" ? "Django est inaccessible. Vérifiez le serveur sur le port 8000." : e?.message || String(e));
const button = (text, onClick, variant = "", disabled = false) => h("button",{type:"button", className:"btn "+variant,onClick,disabled},text);
const notice = (text, type="") => text ? div(cls("notice "+type),text) : null;
function Badge({value, type="neutral"}) { return h("span",cls("badge "+type),value); }
function Section({title, subtitle, children, action}) {
  return h("section",cls("panel"),div(cls("panel-head"),div(null,h("h2",null,title),subtitle && h("p",null,subtitle)),action),children);
}
function PageTitle({title, subtitle, children}) {
  return div(cls("page-title"),div(null,h("h1",null,title),h("p",null,subtitle)),children);
}
function Metric({label,value,detail}) {
  return div(cls("metric"),h("span",cls("metric-label"),label),h("strong",null,value),detail && h("small",null,detail));
}
function DataTable({columns, rows, empty="Aucune donnée."}) {
  return div(cls("table-scroll"),h("table",null,
    h("thead",null,h("tr",null,...columns.map((c,i)=>h("th",{key:i},c)))),
    h("tbody",null, rows.length ? rows.map((r,i)=>h("tr",{key:i},...r.map((cell,j)=>h("td",{key:j},cell)))) :
      h("tr",null,h("td",{colSpan:columns.length,className:"empty"},empty)))));
}
function useLoad(fn, deps=[]) {
  const [state,set] = useState({data:null,error:"",loading:true});
  useEffect(()=>{
    let live=true;
    set({data:null,error:"",loading:true});
    fn().then(data=>{if(live)set({data,error:"",loading:false});})
      .catch(e=>{if(live)set({data:null,error:errorText(e),loading:false});});
    return ()=>{ live=false; };
  },deps);
  return state;
}
function LoadState({state,children}) {
  return state.loading ? notice("Chargement depuis Django…") : state.error ? notice(state.error,"error") : children(state.data);
}

function Login({onLogin}) {
  const [username,setUsername]=useState("");
  const [password,setPassword]=useState("");
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState("");
  async function submit(event) {
    event.preventDefault(); setBusy(true); setError("");
    try {onLogin(await login(username,password));} catch(e){setError(errorText(e));} finally{setBusy(false);}
  }
  return div(cls("login-layout"),
    div(cls("login-brand"),
      div(cls("brand-mark"),"SB"),
      h("h1",null,"Smart-Booking"),
      h("p",null,"Gestion intelligente des réservations hôtelières"),
      div(cls("login-rule")),
      h("h2",null,"Anticiper les annulations. Mieux gérer les réservations."),
      h("p",cls("brand-detail"),"Analyse des données · Machine Learning · Gestion hôtelière")),
    div(cls("login-side"),h("form",{className:"login-card",onSubmit:submit},
      h("h2",null,"Connexion gestionnaire"),h("p",null,"Connectez-vous avec votre compte Smart-Booking."),
      h("label",null,"Nom d’utilisateur",h("input",{autoComplete:"username",required:true,value:username,onChange:e=>setUsername(e.target.value)})),
      h("label",null,"Mot de passe",h("input",{type:"password",autoComplete:"current-password",required:true,value:password,onChange:e=>setPassword(e.target.value)})),
      notice(error,"error"),h("button",{className:"btn primary full",disabled:busy,type:"submit"},busy?"Connexion…":"Se connecter"))));
}
function Bars({items,max=100,format=v=>v+" %"}) {
  return div(cls("bars"),...items.map((r,i)=>div({className:"bar-row",key:i},
    h("span",null,r.label),div(cls("bar-track"),div({className:"bar-fill "+(r.highlight?"gold":""),style:{width:Math.min(100,Math.max(0,r.value/max*100))+"%"}})),h("strong",null,format(r.value)))));
}
function Figure({id,title}) {
  const [url,setUrl]=useState(null); const [error,setError]=useState("");
  useEffect(()=>{
    let live=true, objectUrl;
    image("presentation/figures/"+id+"/").then(blob=>{objectUrl=URL.createObjectURL(blob);if(live)setUrl(objectUrl);else URL.revokeObjectURL(objectUrl);})
      .catch(e=>{if(live)setError(errorText(e));});
    return ()=>{live=false;if(objectUrl)URL.revokeObjectURL(objectUrl);};
  },[id]);
  return h("figure",cls("figure"),h("figcaption",null,title),
    error ? notice(error,"error") : url ? h("img",{src:url,alt:title,loading:"lazy"}) : notice("Chargement de la figure…"));
}
function Overview({report,go}) {
  const live=useLoad(()=>api("dashboard/"));
  const d=report.data?.data;
  const best=report.data?.best;
  return div(cls("page"),
    h(PageTitle,{title:"Vue d’ensemble",subtitle:"Pilotage des réservations et résultats du projet"},button("Nouvelle prédiction",()=>go("simulation"),"primary")),
    div(cls("hero"),div(null,h("p",cls("eyebrow"),"MACHINE LEARNING"),h("h2",null,best ? best["Modèle"] : "Prédiction des annulations"),
      h("p",null,"Le modèle de référence est sélectionné selon le F1-score de validation.")),
      best && div(cls("hero-score"),h("strong",null,pct(best["Recall"])),h("span",null,"Rappel sur le test"))),
    report.error && notice(report.error,"error"),
    d && div(cls("metrics"),h(Metric,{label:"Réservations historiques",value:fmt(d.integrated_rows)}),
      h(Metric,{label:"Après prétraitement",value:fmt(d.train+d.test)}),
      h(Metric,{label:"Variables d’entrée",value:d.raw_features+" → "+d.encoded_features}),
      h(Metric,{label:"Modèles évalués",value:report.data.comparison.length})),
    h(Section,{title:"Activité hôtelière",subtitle:"Données actuelles de la base SQLite, via l’API Django"},
      h(LoadState,{state:live,children:r=>div(cls("metrics"),h(Metric,{label:"Hôtels",value:r.total_hotels}),h(Metric,{label:"Réservations",value:r.total_reservations}),h(Metric,{label:"Confirmées",value:r.confirmed_reservations}),h(Metric,{label:"Risque élevé (actives)",value:r.high_risk_reservations}))})),
    best && h(Section,{title:"Performances du modèle retenu",subtitle:"Résultats du notebook 14 — ensemble de test"},
      h(Bars,{items:["Accuracy","Precision","Recall","F1-score","ROC-AUC"].map(k=>({label:k,value:100*best[k],highlight:k==="Recall"})),format:v=>v.toFixed(2)+" %"})));
}
function Analysis({report}) {
  return div(cls("page"),h(PageTitle,{title:"Données & analyses",subtitle:"Intégration, exploration et prétraitement"}),
    h(LoadState,{state:report,children:r=>{
      const d=r.data;
      return div(cls("stack"),
        div(cls("metrics"),h(Metric,{label:"Observations intégrées",value:fmt(d.integrated_rows)}),h(Metric,{label:"Colonnes initiales",value:d.integrated_columns}),
          h(Metric,{label:"Entraînement",value:fmt(d.train),detail:"Après nettoyage"}),h(Metric,{label:"Test",value:fmt(d.test)})),
        h(Section,{title:"Répartition historique",subtitle:"Hotel Booking + météo de Lisbonne et Faro"},
          h(Bars,{items:d.by_hotel.map(x=>({label:x.hotel,value:x.rate})),format:v=>v.toFixed(2)+" %"}),
          h(DataTable,{columns:["Type d'hôtel","Réservations","Annulées","Taux"],rows:d.by_hotel.map(x=>[x.hotel,fmt(x.size),fmt(x.sum),x.rate+" %"])})),
        h(Section,{title:"Analyse univariée",subtitle:"Figures réelles du notebook 02"},div(cls("fig-grid"),h(Figure,{id:"distribution",title:"Variable cible"}),h(Figure,{id:"lead-time",title:"Délai de réservation"}))),
        h(Section,{title:"Analyse bivariée",subtitle:"Relations entre variables — notebook 03"},div(cls("fig-grid"),h(Figure,{id:"bivariate",title:"Délai et annulation"}),h(Figure,{id:"correlation",title:"Matrice de corrélation"}))),
        h(Section,{title:"Analyse multivariée",subtitle:"AFC, ACM, ACP et associations — notebook 04"},div(cls("fig-grid"),
          h(Figure,{id:"cramer",title:"Associations avec la cible"}),h(Figure,{id:"afc",title:"AFC"}),h(Figure,{id:"acm",title:"ACM"}),h(Figure,{id:"acp",title:"ACP"}))),
        h(Section,{title:"Prétraitement",subtitle:"Notebook 05"},
          div(cls("pipeline"),...["Nettoyage","Séparation Train / Test","Prétraitement ajusté sur Train",d.encoded_features+" variables"].map((s,i)=>h("span",{key:i},s))),
          h("p",null,"La classe cible n’entre pas dans les variables prédictives. Le préprocesseur sauvegardé est réutilisé lors des prédictions.")));
    }}));
}
function Models({report}) {
  return div(cls("page"),h(PageTitle,{title:"Comparaison des modèles",subtitle:"Sept algorithmes, un ensemble de test commun"}),
    h(LoadState,{state:report,children:r=>div(cls("stack"),
      h(Section,{title:"Sélection sur la validation",subtitle:"Le F1 du test est affiché mais ne sert pas à sélectionner le modèle."},
        h(Bars,{items:r.comparison.map(x=>({label:x["Modèle"],value:100*x["F1 validation"],highlight:x["Modèle"]===r.best["Modèle"]})),format:v=>v.toFixed(2)+" %"})),
      h(Section,{title:"Résultats sur le test",subtitle:"Accuracy, précision, rappel, F1-score et ROC-AUC"},
        h(DataTable,{columns:["Modèle","Accuracy","Précision","Rappel","F1","ROC-AUC","F1 validation"],
          rows:r.comparison.map(x=>[x["Modèle"]===r.best["Modèle"]?h("strong",null,x["Modèle"]+" ★"):x["Modèle"],...["Accuracy","Precision","Recall","F1-score","ROC-AUC","F1 validation"].map(k=>pct(x[k]))])})),
      h(Section,{title:"Évaluation graphique"},div(cls("fig-grid"),h(Figure,{id:"roc",title:"Courbes ROC"}),h(Figure,{id:"confusion",title:"Matrice de confusion du modèle retenu"}))),
      h(Section,{title:"Hyperparamètres",subtitle:"Paramètres des modèles sauvegardés — notebook 13/14"},
        ...r.parameters.map((x,i)=>h("details",{key:i,className:"details"},h("summary",null,x["Modèle"]),h("pre",null,x["Paramètres"]))))
    )} ));
}
function Interpret({report}) {
  return div(cls("page"),h(PageTitle,{title:"Interprétation",subtitle:"Comprendre les variables influençant le modèle"}),
    h(LoadState,{state:report,children:r=>div(cls("stack"),
      h(Section,{title:"Importance par permutation",subtitle:"Notebook 15 — baisse du score lorsque la variable est permutée."},
        h(Bars,{items:r.importance.map(x=>({label:x.Variable.replace(/^num__|^cat__/,""),value:x.Importance})),
          max:Math.max(...r.importance.map(x=>x.Importance),0.001),format:v=>v.toFixed(4)})),
      h(Section,{title:"Figure originale"},h(Figure,{id:"importance",title:"Importance des 15 premières variables"})),
      notice("Une importance élevée indique une contribution à la performance prédictive, pas une relation de causalité. Les probabilités estimées ne sont pas une garantie d’annulation."))}));
}
function Simulation({initialReservation}) {
  const [schema,setSchema]=useState(null),[models,setModels]=useState([]),[mode,setMode]=useState(""),[bookings,setBookings]=useState([]);
  const [form,setForm]=useState({}),[automatic,setAutomatic]=useState({}),[tab,setTab]=useState(0),[model,setModel]=useState("");
  const [original,setOriginal]=useState(null),[actual,setActual]=useState(null),[index,setIndex]=useState(0);
  const [results,setResults]=useState([]),[busy,setBusy]=useState(true),[error,setError]=useState(""),[info,setInfo]=useState("");
  useEffect(()=>{
    let live=true;
    Promise.all([api("presentation/form/"),api("predictions/features/"),api("predictions/models/"),list("reservations/")])
      .then(async ([s,expected,m,r])=>{
        const fields=groups.flatMap(([,fields])=>fields.map(([k])=>k));
        if(fields.length!==expected.features.length || expected.features.some(k=>!fields.includes(k)) ||
          s.features.length!==expected.features.length || expected.features.some(k=>!s.features.includes(k))) throw new Error("Le formulaire ne correspond pas au préprocesseur actuel.");
        if(!live)return;
        const available=m.filter(x=>x.available);
        if(!available.length)throw new Error("Aucun modèle disponible sur Django.");
        setSchema(s);setModels(available);setModel((available.find(x=>x.name==="gradient_boosting")||available[0]).name);
        const active=r.filter(x=>["pending","confirmed"].includes(x.status));
        setBookings(active);
        if(initialReservation && active.some(x=>String(x.id)===String(initialReservation))){
          const f=await api("predictions/reservations/"+initialReservation+"/features/");
          if(!live)return;
          setMode(String(initialReservation));setAutomatic(f.automatic_features);setForm(f.automatic_features);setInfo("Renseignez les variables non connues du système.");
        }else{
          const ex=await api("presentation/example/?index=0");
          if(!live)return;
          setForm(ex.input_data);setOriginal(ex.input_data);setActual(ex.actual);
        }
      }).catch(e=>{if(live)setError(errorText(e));}).finally(()=>{if(live)setBusy(false);});
    return()=>{live=false;};
  },[]);
  const clear=()=>{setResults([]);setError("");setInfo("");};
  async function example(query) {
    setBusy(true);clear();setMode("");setAutomatic({});setActual(null);setOriginal(null);
    try{const r=await api("presentation/example/?"+query);setForm(r.input_data);setIndex(r.index);setOriginal(r.input_data);setActual(r.actual);setInfo("Réservation historique chargée.");}
    catch(e){setForm({});setError(errorText(e));}finally{setBusy(false);}
  }
  async function selectReservation(id) {
    clear();setBusy(true);setMode(id);setOriginal(null);setActual(null);setAutomatic({});setForm({});
    try{
      if(id){const r=await api("predictions/reservations/"+id+"/features/");setAutomatic(r.automatic_features);setForm(r.automatic_features);setInfo("Variables automatiques verrouillées. Complétez les autres champs.");}
      else{const r=await api("presentation/example/?index=0");setForm(r.input_data);setIndex(r.index);setOriginal(r.input_data);setActual(r.actual);}
    }catch(e){setError(errorText(e));}finally{setBusy(false);}
  }
  function change(key,value) {setForm(old=>({...old,[key]:value}));setResults([]);setError("");setInfo("");}
  async function predict(all) {
    clear();let input;
    try{input=validate(form,schema.features);}catch(e){setError(errorText(e));return;}
    const names=all?models.map(x=>x.name):[model];
    setBusy(true);
    const path=mode?"predictions/reservations/"+mode+"/predict/":"predictions/predict/";
    let payload=input;
    if(mode){payload=Object.fromEntries(Object.entries(input).filter(([k])=>!(k in automatic)));if(!Object.keys(payload).length)payload=input;}
    const output=[];
    for(const name of names){
      setInfo("Django calcule la prédiction : "+name+"…");
      try{output.push(await api(path,"POST",{model_name:name,input_data:payload}));}
      catch(e){output.push({model_name:name,model_label:models.find(x=>x.name===name)?.label,error:errorText(e)});}
      setResults([...output]);
    }
    setBusy(false);setInfo(output.some(x=>x.error)?"Terminé avec des erreurs.":"Prédictions calculées et enregistrées dans Django.");
  }
  const selected=results.find(x=>x.model_name===model && !x.error)||results.find(x=>!x.error);
  const unchanged=original&&schema&&schema.features.every(k=>String(original[k])===String(form[k]));
  return div(cls("page"),h(PageTitle,{title:"Simulation de prédiction",subtitle:"Les modèles sont exécutés par Django et chaque résultat est enregistré en base."}),
    notice(error,"error"),
    !schema ? notice(busy?"Connexion aux modèles…":"Formulaire indisponible.") :
    div(cls("sim-layout"),
      div(cls("stack"),
        h(Section,{title:"Source de la réservation"},
          h("label",null,"Réservation",h("select",{value:mode,disabled:busy,onChange:e=>selectReservation(e.target.value)},
            h("option",{value:""},"Simulation libre (dataset de test)"),
            ...bookings.map(r=>h("option",{key:r.id,value:r.id},"#"+r.id+" — "+r.hotel_name+" — "+r.arrival_date)))),
          !mode && div(cls("sample-actions"),
            h("input",{type:"number",min:0,max:schema.test_size-1,value:index,disabled:busy,onChange:e=>setIndex(e.target.value),"aria-label":"Ligne de test"}),
            button("Charger",()=>example("index="+encodeURIComponent(index)),"",busy),
            button("Exemple maintenu",()=>example("target=0"),"",busy),button("Exemple annulé",()=>example("target=1"),"",busy)),
          h("small",cls("muted"),mode?"Les valeurs verrouillées proviennent de la réservation Django.":"Les exemples proviennent du jeu de test ; leurs valeurs sont modifiables.")),
        h(Section,{title:"Variables du modèle",subtitle:schema.features.length+" variables avant transformation"},
          div(cls("tabs"),...groups.map(([name],i)=>h("button",{key:i,type:"button",className:i===tab?"active":"",onClick:()=>setTab(i)},name))),
          div(cls("field-grid"),...groups[tab][1].map(([key,label])=>{
            const readOnly=key in automatic;
            const values=schema.choices[key];
            return h("label",{key},label,readOnly&&h("small",cls("auto")," · Automatique"),
              values?h("select",{value:form[key]??"",disabled:busy||readOnly,onChange:e=>change(key,numeric.has(key)&&e.target.value!==""?Number(e.target.value):e.target.value)},
                h("option",{value:""},"Sélectionner…"),
                ...[...new Set([...values,...(form[key]!==undefined&&form[key]!==""?[form[key]]:[])])].map(v=>h("option",{key:String(v),value:v},optionLabel(key,v)))):
              h("input",{type:numeric.has(key)?"number":"text",step:decimals.has(key)?"any":"1",value:form[key]??"",disabled:busy||readOnly,
                onChange:e=>change(key,e.target.value)}));
          })),
          div(cls("step-actions"),button("Précédent",()=>setTab(x=>Math.max(0,x-1)),"",tab===0),button("Suivant",()=>setTab(x=>Math.min(groups.length-1,x+1)),"",tab===groups.length-1)))),
      div(cls("stack"),
        h(Section,{title:"Modèle de prédiction"},
          h("label",null,"Algorithme",h("select",{value:model,disabled:busy,onChange:e=>{setModel(e.target.value);setResults([]);}},...models.map(x=>h("option",{key:x.name,value:x.name},x.label)))),
          button(busy?"Traitement…":"Prédire",()=>predict(false),"primary full",busy),
          button("Comparer tous les modèles",()=>predict(true),"full",busy),
          notice(info),
          selected ? div(cls("prediction "+selected.risk_level),
            h("span",null,"Probabilité d’annulation estimée"),
            h("strong",cls("prediction-value"),probability(selected.probability_percentage)),
            h(Badge,{value:"Risque "+riskLabel(selected.risk_level),type:selected.risk_level}),
            h("h3",null,selected.prediction_label),
            h("p",null,selected.model_label),
            h("p",null,selected.recommendation),
            h("small",null,unchanged?"Classe réelle : "+(actual===1?"Annulée":"Maintenue"):"La classe réelle est inconnue pour ce scénario."),
            h("small",null,"Prédiction enregistrée #"+selected.id)):div(cls("prediction placeholder"),h("span",null,"Résultat"),h("strong",null,"—"),h("p",null,"Lancez une prédiction pour afficher le risque."))),
        results.length>0 && h(Section,{title:"Résultats par modèle"},
          h(DataTable,{columns:["Modèle","Risque / probabilité"],rows:results.map(r=>[r.model_label||r.model_name,r.error?h("small",cls("error-text"),r.error):h(Badge,{type:r.risk_level,value:riskLabel(r.risk_level)+" · "+probability(r.probability_percentage)})])})))));
}
function ReservationForm({onSaved,onCancel,existing}) {
  const resources=useLoad(()=>Promise.all([list("clients/"),list("hotels/")]));
  const [form,setForm]=useState(existing ? {
    user:existing.user,room:existing.room,arrival_date:existing.arrival_date,departure_date:existing.departure_date,
    adults:existing.adults,children:existing.children,babies:existing.babies,deposit_type:existing.deposit_type,
    parking_required:existing.parking_required,special_requests:existing.special_requests||""
  } : {user:"",hotel:"",room:"",arrival_date:"",departure_date:"",adults:2,children:0,babies:0,
    deposit_type:"No Deposit",parking_required:false,special_requests:""});
  const [rooms,setRooms]=useState([]),[busy,setBusy]=useState(false),[error,setError]=useState(""),[info,setInfo]=useState("");
  function update(k,v){
    setForm(f=>({...f,[k]:v,...(!existing&&["hotel","arrival_date","departure_date","adults","children","babies"].includes(k)?{room:""}:{})}));
    if(!existing&&["hotel","arrival_date","departure_date","adults","children","babies"].includes(k))setRooms([]);
    setInfo("");setError("");
  }
  async function availability(){
    setBusy(true);setError("");setRooms([]);setForm(f=>({...f,room:""}));
    try{
      if(!form.hotel||!form.arrival_date||!form.departure_date)throw new Error("Sélectionnez un hôtel et les dates.");
      const guests=Number(form.adults)+Number(form.children)+Number(form.babies);
      if(!Number.isInteger(guests)||guests<1)throw new Error("Nombre de voyageurs invalide.");
      const query=new URLSearchParams({arrival_date:form.arrival_date,departure_date:form.departure_date,guests});
      const rows=await list("hotels/"+form.hotel+"/available-rooms/?"+query);
      setRooms(rows);setInfo(rows.length?rows.length+" chambre(s) disponible(s).":"Aucune chambre disponible.");
    }catch(e){setError(errorText(e));}finally{setBusy(false);}
  }
  async function submit(e){
    e.preventDefault();setBusy(true);setError("");
    try{
      if(!form.user||!form.room)throw new Error("Sélectionnez un client et une chambre disponible.");
      const payload={...form,user:Number(form.user),room:Number(form.room),adults:Number(form.adults),children:Number(form.children),babies:Number(form.babies)};
      delete payload.hotel;
      await api(existing?"reservations/"+existing.id+"/":"reservations/create/",existing?"PATCH":"POST",payload);
      onSaved();
    }catch(e){setError(errorText(e));}finally{setBusy(false);}
  }
  const field=(key,label,type="text")=>h("label",{key},label,h("input",{type,value:form[key],required:type==="date"||type==="number",min:type==="number"?(key==="adults"?1:0):undefined,step:type==="number"?1:undefined,onChange:e=>update(key,e.target.value)}));
  const select=(key,label,options)=>h("label",{key},label,h("select",{value:form[key],required:true,onChange:e=>update(key,e.target.value)},h("option",{value:""},"Sélectionner…"),...options.map(([id,label])=>h("option",{key:id,value:id},label))));
  return h(Section,{title:existing?"Modifier la réservation #"+existing.id:"Créer une réservation",action:button("Fermer",onCancel,"",busy)},
    h(LoadState,{state:resources,children:([clients,hotels])=>h("form",{className:"stack",onSubmit:submit},
      div(cls("field-grid"),select("user","Client",clients.map(r=>[r.id,r.username])),
        existing?h("label",null,"Chambre actuelle",h("input",{value:existing.hotel_name+" — "+existing.room_number,disabled:true})):select("hotel","Hôtel",hotels.filter(x=>x.is_active!==false).map(r=>[r.id,r.name])),
        field("arrival_date","Arrivée","date"),field("departure_date","Départ","date"),field("adults","Adultes","number"),
        field("children","Enfants","number"),field("babies","Bébés","number"),
        select("deposit_type","Acompte",["No Deposit","Non Refund","Refundable"].map(x=>[x,optionLabel("deposit_type",x)]))),
      !existing&&div(cls("stack"),button("Rechercher les chambres disponibles",availability,"",busy),
        select("room","Chambre",rooms.map(r=>[r.id,"N° "+r.number+" · "+r.room_type+" · "+r.price_per_night+" / nuit"]))),
      h("label",cls("checkbox"),h("input",{type:"checkbox",checked:!!form.parking_required,onChange:e=>update("parking_required",e.target.checked)}),"Parking demandé"),
      field("special_requests","Demandes spéciales"),
      notice(error,"error"),notice(info),h("button",{type:"submit",className:"btn primary",disabled:busy},"Enregistrer"))}));
}
function Reservations({go}) {
  const [tick,setTick]=useState(0),[error,setError]=useState(""),[working,setWorking]=useState(false),[filter,setFilter]=useState("all"),[editing,setEditing]=useState(null);
  const state=useLoad(()=>list("reservations/"),[tick]);
  async function status(id,newStatus) {
    if(!window.confirm("Modifier la réservation #"+id+" ?"))return;
    setWorking(true);setError("");
    try{await api("reservations/"+id+"/status/","PATCH",{status:newStatus});setTick(x=>x+1);}catch(e){setError(errorText(e));}finally{setWorking(false);}
  }
  async function remove(id){
    if(!window.confirm("Supprimer définitivement la réservation annulée #"+id+" ?"))return;
    setWorking(true);setError("");
    try{await api("reservations/"+id+"/","DELETE");setTick(x=>x+1);}catch(e){setError(errorText(e));}finally{setWorking(false);}
  }
  return div(cls("page"),h(PageTitle,{title:"Réservations",subtitle:"Réservations enregistrées dans la base de données Django"},
      div(cls("actions"),button("Actualiser",()=>setTick(x=>x+1)),button("Nouvelle réservation",()=>setEditing("new"),"primary"))),
    notice(error,"error"),
    editing&&h(ReservationForm,{key:editing==="new"?"new":editing.id,existing:editing==="new"?null:editing,onCancel:()=>setEditing(null),onSaved:()=>{setEditing(null);setTick(x=>x+1);}}),
    h(Section,{title:"Liste des réservations",action:h("select",{value:filter,onChange:e=>setFilter(e.target.value)},...["all","pending","confirmed","canceled","completed"].map(s=>h("option",{key:s,value:s},s==="all"?"Tous les statuts":statusLabel(s))))},
      h(LoadState,{state,children:rows=>h(DataTable,{columns:["N°","Client","Hôtel","Arrivée","Départ","Statut","Risque","Actions"],
        rows:rows.filter(r=>filter==="all"||r.status===filter).map(r=>[
          "#"+r.id,r.username,r.hotel_name,r.arrival_date,r.departure_date,statusLabel(r.status),
          h(Badge,{value:riskLabel(r.risk_level),type:r.risk_level||"neutral"}),
          div(cls("actions"),...(["pending","confirmed"].includes(r.status)?[
            button("Prédire",()=>go("simulation",r.id),"primary small"),button("Modifier",()=>setEditing(r),"small",working),
            r.status==="pending"?button("Confirmer",()=>status(r.id,"confirmed"),"small",working):button("Terminer",()=>status(r.id,"completed"),"small",working),
            button("Annuler",()=>status(r.id,"canceled"),"small",working)]:r.status==="canceled"&&!r.last_prediction_at?[button("Supprimer",()=>remove(r.id),"small",working)]:[]))
        ])})})));
}
function History(){
  const [tick,setTick]=useState(0);
  const state=useLoad(()=>list("predictions/"),[tick]);
  return div(cls("page"),h(PageTitle,{title:"Historique des prédictions",subtitle:"Résultats sauvegardés par Django",},button("Actualiser",()=>setTick(x=>x+1))),
    h(Section,{title:"Prédictions enregistrées"},h(LoadState,{state,children:rows=>h(DataTable,{columns:["N°","Date","Réservation","Modèle","Annulation","Risque","Classe prédite"],
      rows:rows.map(r=>["#"+r.id,new Date(r.created_at).toLocaleString("fr-FR"),r.reservation?"#"+r.reservation:"Simulation",r.model_label,probability(r.probability_percentage),h(Badge,{value:riskLabel(r.risk_level),type:r.risk_level}),r.prediction_label])})})));
}

const pages=[["overview","Vue d’ensemble","⌂"],["analysis","Données & analyses","▤"],["models","Comparaison","▥"],["interpret","Interprétation","≋"],["simulation","Simulation","↗"],["reservations","Réservations","▣"],["history","Historique","◷"]];
function Workspace({user,onLogout}) {
  const [page,setPage]=useState("overview"),[booking,setBooking]=useState(null);
  const report=useLoad(()=>api("presentation/report/"));
  function go(p,id=null){setBooking(id);setPage(p);window.scrollTo(0,0);}
  let content;
  if(page==="overview")content=h(Overview,{report,go});
  if(page==="analysis")content=h(Analysis,{report});
  if(page==="models")content=h(Models,{report});
  if(page==="interpret")content=h(Interpret,{report});
  if(page==="simulation")content=h(Simulation,{key:booking||"free",initialReservation:booking});
  if(page==="reservations")content=h(Reservations,{go});
  if(page==="history")content=h(History);
  return div(cls("layout"),
    h("aside",cls("sidebar"),div(cls("logo"),div(cls("brand-mark"),"SB"),div(null,h("strong",null,"Smart-Booking"),h("small",null,"Espace gestionnaire"))),
      h("nav",null,...pages.map(([id,label,icon])=>h("button",{key:id,className:page===id?"active":"",onClick:()=>go(id)},h("span",cls("nav-icon"),icon),label))),
      div(cls("sidebar-foot"),h("span",null,"Connecté en tant que"),h("strong",null,user.username),button("Se déconnecter",onLogout,"logout full"))),
    h("main",cls("main"),h("header",cls("topbar"),h("span",null,"Smart-Booking / "+pages.find(x=>x[0]===page)[1]),h("a",{href:"http://127.0.0.1:8000/api/docs/",target:"_blank",rel:"noreferrer"},"Documentation API ↗")),content));
}
function App(){const[user,setUser]=useState(null);return user?h(Workspace,{user,onLogout:()=>{clearSession();setUser(null);}}):h(Login,{onLogin:setUser});}
createRoot(document.getElementById("root")).render(h(App));
