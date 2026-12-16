package com.aura.launcher;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Curiosidades, datos y chistes cortos para Auri. Todo local: sin internet y sin costo. */
final class Curiosities {
    private Curiosities() {
    }

    private static final String[] ALL = {
            // animales y naturaleza
            "🐙 Los pulpos tienen tres corazones y sangre azul.",
            "🍯 La miel no se daña: se han hallado tarros comestibles de hace miles de años.",
            "🦦 Las nutrias de mar se toman de las manos al dormir para no separarse.",
            "🐨 Los koalas tienen huellas dactilares casi iguales a las humanas.",
            "🐦 Los colibríes pueden volar hacia atrás y quedarse quietos en el aire.",
            "🌊 En los caballitos de mar, el macho es quien lleva los huevos.",
            "🐝 Las abejas se comunican bailando: el baile indica dónde hay flores.",
            "🦜 Colombia es el país con más especies de aves del mundo.",
            "🌎 El Amazonas lleva más agua que cualquier otro río del planeta.",
            "🍌 Botánicamente, el banano es una baya… y la fresa no.",
            "🦒 Las jirafas tienen siete huesos en el cuello, igual que tú.",
            "🐬 Los delfines duermen con la mitad del cerebro despierta.",
            "⚡ Un rayo calienta el aire a unos 30.000 °C: más que la superficie del Sol.",
            "🐜 Algunas hormigas forman balsas vivas para sobrevivir a las inundaciones.",
            "🦈 Los tiburones existen desde antes que los árboles.",
            "🦋 Las mariposas saborean con las patas.",
            "🦐 El corazón de un camarón está en su cabeza.",
            "🟫 Los wombats hacen caquitas en forma de cubo.",
            "🐧 Los pingüinos Adelia regalan piedritas para conquistar.",
            "☁️ Una nube común puede pesar más de 500 toneladas.",
            "🎋 Algunos bambúes crecen casi un metro en un solo día.",
            "👅 Tu lengua tiene una huella única, como tus dedos.",
            "❄️ A veces el agua caliente se congela más rápido que la fría. Los científicos aún debaten por qué.",
            // espacio
            "🪐 En Venus un día dura más que un año.",
            "☀️ La luz del Sol tarda unos 8 minutos en llegar a la Tierra.",
            "🚀 En el espacio no se oye nada: no hay aire que lleve el sonido.",
            "🛁 Saturno es menos denso que el agua: flotaría en una bañera gigante.",
            "🌙 La Luna se aleja de la Tierra unos 3,8 cm cada año.",
            "✨ Un año luz son unos 9,46 billones de kilómetros.",
            // cuerpo
            "🧠 Tu cerebro usa cerca del 20 % de la energía de tu cuerpo.",
            "👀 Parpadeas unas 15 a 20 veces por minuto.",
            // tecnología
            "📱 El primer SMS se envió en 1992 y decía “Merry Christmas”.",
            "🖱️ El primer mouse de computador era de madera.",
            "☕ La primera cámara web del mundo vigilaba una cafetera en la Universidad de Cambridge.",
            "📧 La @ se llama “arroba” porque era una antigua unidad de peso y medida.",
            "🤖 La primera versión de Android con nombre de postre fue Cupcake.",
            "📞 El primer celular comercial, el Motorola DynaTAC, pesaba cerca de 800 gramos.",
            "🌐 La primera foto subida a la web fue de una banda de chistes del CERN, en 1992.",
            // Colombia
            "🏔️ Bogotá está a unos 2.600 metros sobre el nivel del mar.",
            "🕯️ El 7 de diciembre se celebra el Día de las Velitas.",
            "🌈 Caño Cristales, en el Meta, es conocido como el río de los cinco colores.",
            "☕ El Paisaje Cultural Cafetero de Colombia es Patrimonio de la Humanidad.",
            "🌊 Colombia tiene costa en dos mares: el Caribe y el Pacífico.",
            // historia
            "🗼 La Torre Eiffel crece unos 15 cm en verano por el calor.",
            "🔢 Los romanos no tenían un símbolo para el cero.",
            // consejos
            "👁️ Regla 20‑20‑20: cada 20 minutos mira algo lejano por 20 segundos.",
            "🔋 Mantener la batería entre 20 % y 80 % ayuda a que dure más años.",
            "💧 Un vaso de agua al despertar le sienta bien a casi todos.",
            "🔄 Reiniciar el teléfono de vez en cuando ayuda a que vaya más fluido.",
            "🔆 El brillo de la pantalla es de lo que más batería gasta.",
            // chistes
            "😄 ¿Qué le dice un 0 a un 8? ¡Bonito cinturón!",
            "🎃 ¿Por qué los programadores confunden Halloween con Navidad? Porque OCT 31 = DEC 25.",
            "🍻 Una consulta SQL entra a un bar, ve dos mesas y pregunta: ¿puedo unirme?",
            "🔌 Mi batería y yo nos parecemos: nos acabamos justo cuando más nos necesitan.",
            "🐢 ¿Cuál es el animal más antiguo? La cebra: está en blanco y negro.",
    };

    private static final List<Integer> bag = new ArrayList<>();
    private static int last = -1;

    /** Siguiente curiosidad: se barajan todas y no se repite ninguna hasta agotarlas. */
    static synchronized String next() {
        if (bag.isEmpty()) {
            for (int i = 0; i < ALL.length; i++) if (i != last) bag.add(i);
            Collections.shuffle(bag);
        }
        last = bag.remove(bag.size() - 1);
        return special(ALL[last]);
    }

    /** Con 1 de cada 6 se prefiere una frase del día (según la fecha). */
    private static String special(String normal) {
        Calendar c = Calendar.getInstance();
        int m = c.get(Calendar.MONTH), d = c.get(Calendar.DAY_OF_MONTH);
        if (m == Calendar.DECEMBER && d == 7 && Math.random() < 0.5) return "🕯️ ¡Hoy es el Día de las Velitas! Que se te llenen de luz la casa y el celular.";
        if (m == Calendar.DECEMBER && d == 24 && Math.random() < 0.5) return "🎄 Hoy es Nochebuena: ¡a estrenar el 24!";
        if (m == Calendar.DECEMBER && d == 25 && Math.random() < 0.5) return "🎁 ¡Feliz Navidad!";
        if (m == Calendar.DECEMBER && d == 31 && Math.random() < 0.5) return "🎆 Último día del año: ¡a despedirlo bonito!";
        if (m == Calendar.JANUARY && d == 1 && Math.random() < 0.5) return "🎉 ¡Feliz año nuevo!";
        return normal;
    }

    /** Milisegundos para leerla con calma. */
    static int readMs(String s) {
        return Math.min(9000, 2800 + s.length() * 55);
    }
}
