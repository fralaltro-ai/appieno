package io.github.fralaltro_ai.appieno.data.parser

import io.github.fralaltro_ai.appieno.domain.model.Station

/**
 * Positions that are wrong in the ministry file, checked by hand one by one.
 * A correction holds only while the ministry publishes the same wrong coordinates: once it changes
 * them, its data wins again.
 *
 * Each entry gives the published position, then the right one, taken from the OpenStreetMap object
 * named in the comment. A station is listed only when the written address confirms that object.
 */
internal object StationCorrections {
    private class Correction(val wrongLat: Double, val wrongLon: Double, val lat: Double, val lon: Double)

    private val BY_ID = mapOf(
        // Agip Eni, Comacchio: way 1256926142
        4085L to Correction(44.7211486, 12.2132447, 44.6910203, 12.2225862),
        // Api-Ip, Cesenatico: node 227908217
        5046L to Correction(44.4014755, 12.1791238, 44.201884, 12.388888),
        // Api-Ip, Suello: node 228290667
        5947L to Correction(45.77322, 9.28778, 45.8115352, 9.3169347),
        // Q8, Pordenone: node 227717080
        7261L to Correction(46.059614, 13.2425249, 45.9643929, 12.6728282),
        // Api-Ip, Tivoli: way 669753517
        9876L to Correction(41.94464900696976, 12.7591609954834, 41.9567308, 12.7800171),
        // Api-Ip, Vicenza: node 227752589
        15335L to Correction(45.5470892, 11.5094335, 45.5540647, 11.5175757),
        // Q8, Tortolì: way 289635620
        16293L to Correction(39.80634884834029, 9.630924761295319, 39.9233886, 9.6551235),
        // Q8, Bolzano: node 221915621
        20257L to Correction(46.4787913, 11.3066031, 46.4847474, 11.2941725),
        // Api-Ip, Bari: node 5851842882
        21816L to Correction(41.154287465885396, 16.865812093019485, 41.1251806, 16.8545333),
        // Socogas, Bruzolo: node 12394929887
        22077L to Correction(45.13694774029446, 7.175960540771484, 45.1314479, 7.1973085),
        // Api-Ip, Vernole: node 5851842369
        22915L to Correction(40.273576806898944, 18.302484940297752, 40.2903391, 18.2997384),
        // Q8, Caltagirone: node 2341799673
        24624L to Correction(37.28794694731108, 14.376818775463125, 37.2104746, 14.5156531),
        // Cancellieri carburanti, Fabrica Di Roma: way 475759849
        25227L to Correction(42.29795170000001, 12.379727, 42.3267188, 12.3236022),
        // Pompe Bianche, Treia: node 11307720273
        30405L to Correction(43.277419150095774, 13.304161727428436, 43.2707912, 13.2743141),
        // Api-Ip, Cascina: node 228078237
        30850L to Correction(43.6340712867068, 10.58691142573241, 43.6697439, 10.5049783),
        // Api-Ip, Falconara Marittima: node 10736062465
        34561L to Correction(43.62064750293763, 13.419292196631432, 43.631275, 13.3949688),
        // Esso, Udine: node 228060095
        35355L to Correction(46.01779000000001, 13.2325, 46.0165821, 13.2569841),
        // Agip Eni, Magliano Sabina: node 227994719
        36843L to Correction(42.364143, 12.4788065, 42.31711, 12.492753),
        // Q8, Marsala: node 14125807155
        38759L to Correction(37.74030035354759, 12.493997141718864, 37.7189553, 12.5227699),
        // Esso, Pattada: way 502104527
        43198L to Correction(40.568948415294855, 9.060577729684853, 40.5761696, 9.1016699),
        // Api-Ip, San Demetrio ne' Vestini: way 813619892
        47045L to Correction(42.27254159068116, 13.561917937646967, 42.2895829, 13.5497963),
        // Pompe Bianche, Valduggia: node 5853344352
        47096L to Correction(45.68329076949886, 8.324762165181662, 45.7215499, 8.3192518),
        // Esso, Serrenti: way 273339819
        47761L to Correction(39.53564380873283, 8.925463242432764, 39.4846412, 8.9821576),
        // Q8, Città Sant'Angelo: node 228265022
        50889L to Correction(42.491147835066094, 14.00025014219591, 42.4979815, 14.1052409),
        // Api-Ip, Gioia Tauro: node 1896529292
        52665L to Correction(38.4230921, 15.9112539, 38.4070386, 15.9199351),
        // Pompe Bianche, Chieri: way 1072974713
        52723L to Correction(45.0046698, 7.803447, 44.9948873, 7.8062582),
        // Agip Eni, Donnas: node 4010771382
        53321L to Correction(45.5913588, 7.7793792, 45.6017541, 7.7856345),
        // Retitalia, Andorno Micca: node 5851836851
        53495L to Correction(45.558527085451665, 8.042498609332394, 45.6089845, 8.0546623),
        // Pompe Bianche, Dorgali: node 266920395
        53534L to Correction(40.2735257809962, 9.586719274520874, 40.2938355, 9.5831704),
        // Api-Ip, Faenza: node 5851843171
        53699L to Correction(44.4104704, 12.2028032, 44.2816176, 11.8711339),
        // Pompe Bianche, Brescia: node 309115400
        53956L to Correction(45.5278592, 10.223616, 45.5460749, 10.229696),
        // Tamoil, Monteprandone: way 238292470
        54005L to Correction(42.90764142247721, 13.87523889541626, 42.9021742, 13.8612747),
        // Agip Eni, Stresa: node 7274146489
        54337L to Correction(45.9394031, 8.5709897, 45.8893137, 8.5229471),
        // Esso, Morozzo: node 5305560630
        54663L to Correction(44.384256, 7.8184448, 44.41481, 7.7000266),
        // Pompe Bianche, Gela: node 10776310837
        54786L to Correction(37.0634381, 14.2279785, 37.064351, 14.2624412),
        // Agip Eni, Appignano: node 5851845625
        54930L to Correction(43.34975350710338, 13.345225805664063, 43.3605666, 13.3525676),
        // Pompe Bianche, Isola d'Asti: node 227797130
        54937L to Correction(44.83053, 8.17852, 44.8156694, 8.1543212),
        // Esso, Borgo San Dalmazzo: node 227959354
        55088L to Correction(44.3149332, 7.4781618, 44.3314159, 7.4938712),
        // Api-Ip, Cascinette d'Ivrea: way 1483655993
        55214L to Correction(45.1108359, 7.6992106, 45.4837273, 7.9059398),
        // Agip Eni, Palagonia: node 10563208259
        55443L to Correction(37.22991951814937, 14.524738944472787, 37.3312896, 14.7521979),
        // Pompe Bianche, Villa Santa Maria: node 12088563957
        55473L to Correction(44.7821698, 7.9091788, 41.9461431, 14.3564307),
        // Europam, Cervere: node 5851837656
        55835L to Correction(44.5411843, 7.7710643, 44.6300481, 7.783733),
        // Api-Ip, Milano: node 226949617
        56142L to Correction(45.4713, 9.1919, 45.4004908, 9.2098671),
        // Europam, Capannori: node 227812927
        56444L to Correction(43.8644075, 10.5184765, 43.8884644, 10.5352253),
        // Pompe Bianche, Macerata: way 289085147
        56703L to Correction(43.2946729, 13.4362074, 43.2723658, 13.4283616),
        // Pompe Bianche, Villaga: way 589318707
        56783L to Correction(45.3640192, 11.5245056, 45.3793028, 11.5529122),
        // Agip Eni, Avigliana: node 227807000
        56789L to Correction(45.07568791268255, 7.392734778113663, 45.0849266, 7.4038892),
        // CONAD, Savigliano: node 8846802204
        56863L to Correction(44.64645880015935, 7.66293476562498, 44.648016, 7.6465327),
        // Q8, Mazara Del Vallo: node 14105897966
        56989L to Correction(37.7913375, 12.4495333, 37.6467691, 12.6080011),
        // Tamoil, Loiri Porto San Paolo: node 5874505017
        57192L to Correction(40.8447233, 9.4939456, 40.8374311, 9.5538461),
        // Api-Ip, Camaiore: node 227946865
        57674L to Correction(43.8960128, 10.2301696, 43.9389904, 10.3002711),
        // Tamoil, Camastra: node 5851837675
        57739L to Correction(37.2512842, 13.7943005, 37.2631043, 13.793325),
        // Q8, Tolentino: way 312302786
        57799L to Correction(43.188006, 13.2893127, 43.1958221, 13.2665929),
        // Api-Ip, Camaiore: node 227946854
        57818L to Correction(43.8914765, 10.2456096, 43.9056634, 10.2363186),
        // Esso, Mondovì: node 10119889704
        58255L to Correction(44.39826, 7.816348, 44.4346181, 7.8498927),
        // Agip Eni, Porto Sant'Elpidio: node 5851837919
        58418L to Correction(43.2317095, 13.773034, 43.2855989, 13.7408522),
        // Retitalia, Acqui Terme: node 5851832951
        58618L to Correction(44.6756687, 8.4637652, 44.6792014, 8.4513704),
        // Agip Eni, Sassuolo: node 1987703468
        58997L to Correction(44.54195, 10.80386, 44.535497, 10.7780801),
        // EOS, Gela: node 10776310730
        59188L to Correction(37.0966308, 14.2755398, 37.0841236, 14.2680766),
        // Agip Eni, Siracusa: node 9683202935
        59279L to Correction(37.0849791, 15.2845003, 37.066015, 15.2763484),
        // Q8, Olbia: way 150572395
        59370L to Correction(40.923576, 9.496443, 40.9108677, 9.5057801),
        // Agip Eni, Borgo Valsugana: node 227024618
        59654L to Correction(46.046192, 11.452369, 46.0552954, 11.4699664),
        // Pompe Bianche, Misterbianco: node 611015888
        60219L to Correction(37.5652352, 14.8996096, 37.5173748, 15.013688),
        // Pompe Bianche, Busca: node 4603571864
        60275L to Correction(44.51625, 7.47662, 44.5009777, 7.4909135),
        // Agip Eni, Catania: node 643865530
        60533L to Correction(37.4732554, 15.0564579, 37.4806983, 15.0631213),
        // Iblea Petroli, Siracusa: node 6437399418
        60748L to Correction(37.0867247, 15.2870577, 37.0679596, 15.2869579),
        // Q8, Busto Garolfo: node 226907165
        61149L to Correction(45.4688768, 9.2012544, 45.5459614, 8.909947),
        // Q8, Romentino: node 14429366591
        61154L to Correction(45.4688768, 9.2012544, 45.4566953, 8.7138829),
        // Api-Ip, Motta Sant'Anastasia: node 10127107226
        61173L to Correction(37.5599, 14.97187, 37.5204847, 14.9675672),
        // Esso, Mondovì: node 10119889704
        62711L to Correction(44.39826, 7.816348, 44.4346181, 7.8498927),
        // Q8, Carlentini: node 9686718773
        62867L to Correction(37.3081961, 15.0029618, 37.2759641, 14.9637423),
        // PETROLITALIA, Albaredo d'Adige: way 314345050
        63253L to Correction(45.3095, 11.2768, 45.32118, 11.2807591),
        // Esso, Caltagirone: node 5851840954
        63281L to Correction(37.2410999, 14.5159303, 37.2301045, 14.5241623),
        // Esso, Caltanissetta: node 2111052550
        63891L to Correction(37.4846734, 14.03123, 37.4914345, 14.0392327),
        // Q8, Racalmuto: node 10086222554
        64190L to Correction(37.396475331463506, 13.699338462231458, 37.4038129, 13.7388125)
    )

    fun apply(station: Station): Station {
        val correction = BY_ID[station.idImpianto] ?: return station
        if (station.lat != correction.wrongLat || station.lon != correction.wrongLon) return station
        return station.copy(lat = correction.lat, lon = correction.lon)
    }
}
