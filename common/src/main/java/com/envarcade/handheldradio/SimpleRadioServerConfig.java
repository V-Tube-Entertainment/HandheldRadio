package com.envarcade.handheldradio;

import com.codinglitch.lexiconfig.LexiconfigApi;
import com.codinglitch.lexiconfig.annotations.Lexicon;
import com.codinglitch.lexiconfig.annotations.LexiconEntry;
import com.codinglitch.lexiconfig.annotations.LexiconPage;
import com.codinglitch.lexiconfig.classes.LexiconData;
import com.codinglitch.lexiconfig.classes.LexiconPageData;
import com.envarcade.handheldradio.central.ConfigHolder;
import com.envarcade.handheldradio.compat.CompatibilityInstance;

@Lexicon(name = CommonSimpleRadio.ID+"-server", location = LexiconfigApi.Location.SERVER)
public class SimpleRadioServerConfig extends LexiconData {
    @LexiconPage(comment = "These are the configurations for the wires.")
    public Wire wire = new Wire();

    @LexiconPage(comment = "These are the configurations for the transceiver item.")
    public Transceiver transceiver = new Transceiver();

    @LexiconPage(comment = "These are the configurations for the walkie talkie item.")
    public WalkieTalkie walkie_talkie = new WalkieTalkie();

    @LexiconPage(comment = "These are the configurations for the receiver block.")
    public Receiver receiver = new Receiver();

    @LexiconPage(comment = "These are the configurations for the transmitter block.")
    public Transmitter transmitter = new Transmitter();

    @LexiconPage(comment = "These are the configurations for the radio block.")
    public Radio radio = new Radio();

    @LexiconPage(comment = "These are the configurations for the microphone block.")
    public Microphone microphone = new Microphone();

    @LexiconPage(comment = "These are the configurations for the speaker block.")
    public Speaker speaker = new Speaker();

    @LexiconPage(comment = "These are the configurations for the antenna block.")
    public Antenna antenna = new Antenna();

    @LexiconPage(comment = "These are the general configurations for frequencies.")
    public Frequency frequency = new Frequency();

    @LexiconPage(comment = "These are the configurations for transceiver batteries.")
    public Battery battery = new Battery();

    @LexiconPage(comment = "These are the configurations for radio upgrade modules.")
    public Upgrades upgrades = new Upgrades();

    @LexiconPage(comment = "These are the configurations for the audio loader block.")
    public AudioLoader audio_loader = new AudioLoader();

    @LexiconPage(comment = "These are the configurations for the dish block.")
    public Dish dish = new Dish();

    @LexiconPage(comment = "These are the configurations for the dish array. Powers are those of a 3x3 array, and grow with its area: a 5x5 has about 2.8 times as much, a 7x7 about 5.4 times.")
    public DishArray dish_array = new DishArray();

    @LexiconPage(comment = "These are the configurations for the relay tower block.")
    public Relay relay = new Relay();

    @LexiconPage(comment = "These are the configurations for the distress beacon block.")
    public DistressBeacon distress_beacon = new DistressBeacon();

    @LexiconPage(comment = "These are the configurations for the announcer block.")
    public Announcer announcer = new Announcer();

    @LexiconPage(comment = "These are the configurations for the intercom block.")
    public Intercom intercom = new Intercom();

    @LexiconPage(comment = "These are the configurations for weather, altitude and other environmental interference.")
    public Environment environment = new Environment();

    @LexiconPage(comment = "These are the configurations for ALL types of routers (such as Receivers, Transmitters, Listeners, and Speakers).")
    public Router router = new Router();

    @LexiconPage(comment = "These are the general configurations for compatibilities.")
    public Compatibilities compatibilities = new Compatibilities();

    public static class Transceiver extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is how effective the transceiver is at receiving signals, and is essentially a flat bonus to transmission power. Defaults to 200.")
        public Integer receptionPower = 200;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 20.")
        public Integer receptionFloor = 10;

        @LexiconEntry(comment = "This is the transmission power for frequency modulation. Defaults to 1000.")
        public Integer transmissionPowerFM = 1000;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 200.")
        public Integer diminishThresholdFM = 200;

        @LexiconEntry(comment = "This is the range after which players can no longer be heard for amplitude modulation. Defaults to 1800.")
        public Integer transmissionPowerAM = 1800;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 300.")
        public Integer diminishThresholdAM = 300;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "This is the cooldown in ticks after using. Defaults to 20.")
        public Integer cooldown = 20;

        @LexiconEntry(comment = "This is the range for the transceiver that it can hear from. Defaults to 4.")
        public Integer listeningRange = 4;
        @LexiconEntry(comment = "This is the range for the transceiver in which the audio played from it can be heard. Defaults to 4.")
        public Integer speakingRange = 4;

        @LexiconEntry(comment = "When false, removes the transceiver recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class WalkieTalkie extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is how effective the walkie is at receiving signals, and is essentially a flat bonus to transmission power. Defaults to 100.")
        public Integer receptionPower = 100;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 20.")
        public Integer receptionFloor = 20;

        @LexiconEntry(comment = "This is the transmission power for frequency modulation. Defaults to 500.")
        public Integer transmissionPowerFM = 500;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 100.")
        public Integer diminishThresholdFM = 100;

        @LexiconEntry(comment = "This is the range after which players can no longer be heard for amplitude modulation. Defaults to 900.")
        public Integer transmissionPowerAM = 900;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 200.")
        public Integer diminishThresholdAM = 200;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "This is the cooldown in ticks after using. Defaults to 60.")
        public Integer cooldown = 60;

        @LexiconEntry(comment = "This is the range for the walkie that it can hear from. Defaults to 4.")
        public Integer listeningRange = 4;
        @LexiconEntry(comment = "This is the range for the walkie in which the audio played from it can be heard. Defaults to 4.")
        public Integer speakingRange = 4;

        @LexiconEntry(comment = "When true, replaces the walkie talkie with the spuddie talkie. Defaults to true.")
        public Boolean spuddieTalkie = true;

        @LexiconEntry(comment = "When false, removes both the spuddie and walkie recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Wire extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "MULTIPLICATIVE";
        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 0.01.")
        public Double transmissionDiminishment = 0.01d;
        @LexiconEntry(comment = "This is the amount of time (in ticks) per block a wire takes to relay data. Defaults to 4.")
        public Integer transmissionTime = 4;

        @LexiconEntry(comment = "This is the amount of time (in ticks) between each header sent. Defaults to 5.")
        public Integer headerInterval = 5;

        @LexiconEntry(comment = "This is the range a wire can reach before breaking. Defaults to 12.")
        public Double range = 12d;

        @LexiconEntry(comment = "This is the amount of time (in ticks) a wire can survive while being invalid (no connections or out of range) before breaking. Defaults to 5.")
        public Integer invalidDeathTime = 5;

        @LexiconEntry(comment = "This is the amount of time (in ticks) between each effect for a wire. Can be disabled by setting to -1. Defaults to 5.")
        public Integer effectInterval = 5;
    }

    public static class Transmitter extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the capability of this item to make use of antennas. Essentially acts as a multiplier for the antenna score. Defaults to 10.")
        public Integer antennaAptitude = 10;

        @LexiconEntry(comment = "This is the transmission power for frequency modulation. Defaults to 3000.")
        public Integer transmissionPowerFM = 3300;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 300.")
        public Integer diminishThresholdFM = 300;

        @LexiconEntry(comment = "This is the range after which players can no longer be heard for amplitude modulation. Defaults to 4400.")
        public Integer transmissionPowerAM = 4400;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 500.")
        public Integer diminishThresholdAM = 500;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "When false, removes the transmitter recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class DistressBeacon extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the capability of this item to make use of antennas. Essentially acts as a multiplier for the antenna score. Defaults to 0.")
        public Integer antennaAptitude = 0;

        @LexiconEntry(comment = "This is the transmission power for frequency modulation. Defaults to 6000.")
        public Integer transmissionPowerFM = 6000;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 300.")
        public Integer diminishThresholdFM = 300;

        @LexiconEntry(comment = "This is the range after which players can no longer be heard for amplitude modulation. Defaults to 8000.")
        public Integer transmissionPowerAM = 8000;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 500.")
        public Integer diminishThresholdAM = 500;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "When false, removes the distress beacon recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Announcer extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the longest message an announcer can record, in seconds. Messages are saved with the world at about 5 KB a second. Defaults to 20.")
        public Integer maxSeconds = 20;

        @LexiconEntry(comment = "When false, removes the announcer recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Intercom extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the range that an intercom which is switched on can hear from. Defaults to 4.")
        public Integer listeningRange = 4;

        @LexiconEntry(comment = "This is the range in which an intercom can be heard. Defaults to 16.")
        public Integer speakingRange = 16;

        @LexiconEntry(comment = "When false, removes the intercom recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Receiver extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the capability of this item to make use of antennas. Essentially acts as a multiplier for the antenna score. Defaults to 10.")
        public Integer antennaAptitude = 10;

        @LexiconEntry(comment = "This is how effective the receiver is at receiving signals, and is essentially a flat bonus to transmission power. Defaults to 300.")
        public Integer receptionPower = 300;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 20.")
        public Integer receptionFloor = 20;

        @LexiconEntry(comment = "When false, removes the receiver recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Radio extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is how effective the radio is at receiving signals, and is essentially a flat bonus to transmission power. Defaults to 100.")
        public Integer receptionPower = 100;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 50.")
        public Integer receptionFloor = 50;

        @LexiconEntry(comment = "This is the range for the radio in which the audio played from it can be heard. Defaults to 24.")
        public Integer speakingRange = 24;

        @LexiconEntry(comment = "When false, removes the radio recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Microphone extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the range for the microphone that it can hear from. Defaults to 8.")
        public Integer listeningRange = 8;

        @LexiconEntry(comment = "This is how often (in ticks) the microphone will update its redstone signal according to its activity. Defaults to 5.")
        public Integer redstonePolling = 5;

        @LexiconEntry(comment = "When false, removes the microphone recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Speaker extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the range for the radio in which the audio transmitted from it can be heard. Defaults to 32.")
        public Integer speakingRange = 32;

        @LexiconEntry(comment = "This is how often (in ticks) the speaker will update its redstone signal according to its activity. Defaults to 5.")
        public Integer redstonePolling = 5;

        @LexiconEntry(comment = "When false, removes the speaker recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Antenna extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the maximum distance an antenna can travel without support before falling. CAUTION: SETTING THIS TOO HIGH MAY CAUSE LAG WITH LARGE ANTENNAS. Defaults to 8.")
        public Integer maxDistance = 8;

        @LexiconEntry(comment = "When false, removes the antenna recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Frequency extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is how many whole places (digits before the period) can exist in a frequency. Defaults to 3.")
        public Integer wholePlaces = 3;

        @LexiconEntry(comment = "This is how many decimal places (digits after the period) can exist in a frequency. Defaults to 2.")
        public Integer decimalPlaces = 2;

        @LexiconEntry(comment = "This is the default frequency to be provided to frequency-holding items. When set to auto-generate, will generate a pattern of zeros equal to the wholePlaces and decimalPlaces configurations, i.e. '000.00' by default. Defaults to auto-generate.")
        public String defaultFrequency = "auto-generate";

        @LexiconEntry(comment = "The base amount of interference to give to all AM radio transmissions. Defaults to 15.")
        public Double baseAMInterference = 15d;
        @LexiconEntry(comment = "The base amount of interference to give to all FM radio transmissions. Defaults to 2.")
        public Double baseFMInterference = 2d;

        @LexiconEntry(comment = "Whether or not the radios work across dimensions. Defaults to false.")
        public Boolean crossDimensional = false;
        @LexiconEntry(comment = "The base amount of interference to give to radio transmission per block across dimensions. Defaults to 4.")
        public Double dimensionalInterference = 4d;

        @LexiconEntry(comment = "The packet buffer for packet transmission. You likely won't need to worry about this. Defaults to 2.")
        public Integer packetBuffer = 2;
    }

    public static class Battery extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "When false, handheld transceivers never run out of power and batteries are ignored entirely. Defaults to true.")
        public Boolean enabled = true;

        @LexiconEntry(comment = "How much charge a transceiver holds with no battery module fitted. At the default drain this is about five minutes of continuous loud talking, or twenty minutes of holding the key down in silence. Defaults to 24000.")
        public Integer capacity = 24000;

        @LexiconEntry(comment = "How much extra charge each grade of fitted battery module adds. Defaults to 12000.")
        public Integer capacityPerGrade = 12000;

        @LexiconEntry(comment = "Charge spent per tick while transmitting at full voice activity. Quieter transmission costs proportionally less, down to the floor set by minimumDrain. Defaults to 4.")
        public Integer drainPerTick = 4;

        @LexiconEntry(comment = "The least fraction of drainPerTick a transmission can cost, as a fraction. Holding the key down in silence still runs the set down, just far more slowly than actually talking. Defaults to 0.25.")
        public Double minimumDrain = 0.25d;

        @LexiconEntry(comment = "Charge spent per tick simply for being switched on and listening. Defaults to 0, meaning only transmitting costs power.")
        public Integer idleDrainPerTick = 0;

        @LexiconEntry(comment = "Charge recovered per tick by each grade of fitted solar module, while in daylight under open sky. Defaults to 2.")
        public Integer solarPerGrade = 2;

        @LexiconEntry(comment = "Charge restored by one piece of redstone dust placed in a Radiosmithing Station module bay. Defaults to 4800.")
        public Integer redstoneCharge = 4800;
    }

    public static class Upgrades extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "When false, installed upgrade modules have no effect. Defaults to true.")
        public Boolean enabled = true;

        @LexiconEntry(comment = "How many upgrade modules may be fitted to a single radio, transmitter, receiver or relay. Defaults to 3.")
        public Integer capacity = 3;

        @LexiconEntry(comment = "The bonus a range module grants per grade, as a fraction of base power. At 0.25 an iron range module gives +25% and a netherite one +100%. Applies to transmission power and reception power alike. Defaults to 0.25.")
        public Double rangePerGrade = 0.25d;

        @LexiconEntry(comment = "How much of a transmission's interference a clarity module removes per grade, as a fraction. At 0.15 an iron clarity module cuts interference by 15% and a netherite one by 60%. Defaults to 0.15.")
        public Double clarityPerGrade = 0.15d;

    }

    public static class AudioLoader extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the capability of this block to make use of antennas. Essentially acts as a multiplier for the antenna score. Defaults to 10.")
        public Integer antennaAptitude = 10;

        @LexiconEntry(comment = "This is the transmission power for frequency modulation. Defaults to 3300.")
        public Integer transmissionPowerFM = 3300;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 300.")
        public Integer diminishThresholdFM = 300;

        @LexiconEntry(comment = "This is the range after which the track can no longer be heard for amplitude modulation. Defaults to 4400.")
        public Integer transmissionPowerAM = 4400;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 500.")
        public Integer diminishThresholdAM = 500;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "The volume the loaded track is broadcast at. Defaults to 1.")
        public Double volume = 1d;

        @LexiconEntry(comment = "When false, removes the audio loader recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Dish extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the capability of this block to make use of antennas. Essentially acts as a multiplier for the antenna score. Defaults to 16.")
        public Integer antennaAptitude = 16;

        @LexiconEntry(comment = "This is how effective the dish is at receiving signals arriving straight down its axis, and is essentially a flat bonus to transmission power. Far higher than an ordinary receiver, which is the point of aiming one. Defaults to 2000.")
        public Integer receptionPower = 2000;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 20.")
        public Integer receptionFloor = 20;

        @LexiconEntry(comment = "The half-angle of the dish's beam, in degrees. A transmission arriving within this many degrees of where the dish points is received at full strength, tapering off to the edge. Defaults to 30.")
        public Double coneAngle = 30d;

        @LexiconEntry(comment = "The fraction of its power a dish retains for transmissions arriving from outside its beam entirely. At 0.05 a badly aimed dish is far worse than a plain receiver, which is the trade for its reach. Defaults to 0.05.")
        public Double offAxisPower = 0.05d;

        @LexiconEntry(comment = "Extra multiplier applied to a dish's power when it is aimed at the sky and the transmission comes from another celestial body. This is what makes talking to orbit or another planet practical. Defaults to 4.")
        public Double orbitalBonus = 4d;

        @LexiconEntry(comment = "When false, removes the dish recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class DishArray extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is how effective a 3x3 array is at receiving signals arriving straight down its axis, and is essentially a flat bonus to transmission power. Defaults to 4000.")
        public Integer receptionPower = 4000;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 20.")
        public Integer receptionFloor = 20;

        @LexiconEntry(comment = "This is the transmission power of a 3x3 array for frequency modulation, straight down its axis. Defaults to 5000.")
        public Integer transmissionPowerFM = 5000;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 300.")
        public Integer diminishThresholdFM = 300;

        @LexiconEntry(comment = "This is the transmission power of a 3x3 array for amplitude modulation, straight down its axis. Defaults to 6500.")
        public Integer transmissionPowerAM = 6500;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 500.")
        public Integer diminishThresholdAM = 500;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "The half-angle of the beam of a 3x3 array, in degrees. Larger arrays have a proportionally narrower one: at 20, a 5x5 has 12 and a 7x7 about 8.6. Defaults to 20.")
        public Double coneAngle = 20d;

        @LexiconEntry(comment = "The fraction of its power an array retains outside its beam. Defaults to 0.05.")
        public Double offAxisPower = 0.05d;

        @LexiconEntry(comment = "Extra multiplier applied to an array's power when it is aimed at the sky and the other end is on another celestial body. Defaults to 4.")
        public Double orbitalBonus = 4d;

        @LexiconEntry(comment = "When false, removes the dish array and dish panel recipes. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Relay extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "This is the capability of this block to make use of antennas. Essentially acts as a multiplier for the antenna score. Defaults to 12.")
        public Integer antennaAptitude = 12;

        @LexiconEntry(comment = "This is how effective the relay is at picking up the signal it will rebroadcast, and is essentially a flat bonus to incoming transmission power. Defaults to 400.")
        public Integer receptionPower = 400;

        @LexiconEntry(comment = "Effectively, this is the *floor* for which reception power can reduce travel distance to. Defaults to 20.")
        public Integer receptionFloor = 20;

        @LexiconEntry(comment = "This is the transmission power for frequency modulation. Defaults to 3300.")
        public Integer transmissionPowerFM = 3300;

        @LexiconEntry(comment = "This is the threshold of transmission power in frequency modulation at which it begins to have an auditory effect. Defaults to 300.")
        public Integer diminishThresholdFM = 300;

        @LexiconEntry(comment = "This is the range after which players can no longer be heard for amplitude modulation. Defaults to 4400.")
        public Integer transmissionPowerAM = 4400;

        @LexiconEntry(comment = "This is the threshold of transmission power in amplitude modulation at which it begins to have an auditory effect. Defaults to 500.")
        public Integer diminishThresholdAM = 500;

        @LexiconEntry(comment = "This is the method of diminishment to use. ADDITIVE subtracts a flat amount, while MULTIPLICATIVE subtracts a percentage from the initial transmission power. Defaults to ADDITIVE.")
        public String diminishmentMethod = "ADDITIVE";

        @LexiconEntry(comment = "This is how much transmission power diminishes per block. Defaults to 1.")
        public Double transmissionDiminishment = 1d;

        @LexiconEntry(comment = "The fraction of its full transmission power a relay restores when rebroadcasting. At 1.0 a relay fully refreshes the signal, so chained towers extend range indefinitely. Lower it to make long chains degrade. Defaults to 1.")
        public Double restoration = 1d;

        @LexiconEntry(comment = "How many times a single transmission may be relayed before relays refuse to rebroadcast it. Guards against very long tower chains costing performance. Set to -1 for no limit. Defaults to 8.")
        public Integer maxHops = 8;

        @LexiconEntry(comment = "When false, removes the relay tower recipe. Defaults to true.")
        public Boolean enabled = true;
    }

    public static class Environment extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "When false, weather and altitude have no effect on transmissions. Defaults to true.")
        public Boolean enabled = true;

        @LexiconEntry(comment = "Extra transmission diminishment per block while it is raining or snowing at either end of a transmission. Defaults to 0.35.")
        public Double rainInterference = 0.35d;

        @LexiconEntry(comment = "Extra transmission diminishment per block while it is thundering in the level. Applies instead of rainInterference, not in addition to it. Defaults to 0.9.")
        public Double thunderInterference = 0.9d;

        @LexiconEntry(comment = "How much of the weather penalty frequency modulation suffers, as a fraction. Amplitude modulation always takes it in full; at 0.25 an FM transmission takes only a quarter as much, which is the cost of AM's greater range. Defaults to 0.25.")
        public Double frequencyWeatherResistance = 0.25d;

        @LexiconEntry(comment = "How much of the base diminishment is cancelled out at or above altitudeOptimum, as a fraction. Only applies where the sky is visible. At 0.4, an antenna high in open air loses 40% less power per block. Set to 0 to disable altitude benefits. Defaults to 0.4.")
        public Double altitudeBenefit = 0.4d;

        @LexiconEntry(comment = "The altitude (Y level) at or above which altitudeBenefit is applied in full. Below this, the benefit scales down linearly towards altitudeBaseline. Defaults to 192.")
        public Integer altitudeOptimum = 192;

        @LexiconEntry(comment = "The altitude (Y level) considered neutral ground. No altitude benefit is given here, and the obstructed penalty deepens below it. Defaults to 64.")
        public Integer altitudeBaseline = 64;

        @LexiconEntry(comment = "Extra transmission diminishment per block where the sky cannot be seen, doubling at the bottom of the level. This is what makes an antenna out under open sky worth building rather than one buried indoors. Set to 0 to disable. Defaults to 0.6.")
        public Double obstructedPenalty = 0.6d;
    }

    public static class Router extends LexiconPageData implements ConfigHolder {
        @LexiconEntry(comment = "How many sources should be compiled for reading audio levels? Affects the rate of updates for activity levels. Changing this value greatly may cause unexpected results. Defaults to 10.")
        public Integer compileAmount = 10;

        @LexiconEntry(comment = "The factor of audio signal energy for converting to redstone signals. Higher values will cause lower redstone signals, and vice versa. Defaults to 20.")
        public Double activityRedstoneFactor = 1500d;
        @LexiconEntry(comment = "How long (in ticks) before activity expiry can we resend an update? Defaults to 2.")
        public Integer activityForgiveness = 2;
        @LexiconEntry(comment = "How long (in ticks) should a router stay active after receiving audio data? Affects the rate of updates for activity checks. Defaults to 20.")
        public Integer activityTime = 20;

        @LexiconEntry(comment = "[EXPERIMENTAL] Pick up audio from the world, not just players. Defaults to false.")
        public Boolean soundListening = false;

        @LexiconEntry(comment = "[EXPERIMENTAL] Pick up audio from speakers, can cause feedback loops. Defaults to false.")
        public Boolean feedbackListening = false;
    }

    public static class Compatibilities extends LexiconPageData {
        @LexiconPage(comment = "These are the configurations for the optional dependency Voice Chat Interaction.")
        public VoiceChatInteraction voice_chat_interaction = new VoiceChatInteraction();

        public static class VoiceChatInteraction extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Voice Chat Interaction. Defaults to false. (NON-FUNCTIONAL)")
            public Boolean enabled = false;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Vibrative Voice.")
        public VibrativeVoice vibrative_voice = new VibrativeVoice();

        public static class VibrativeVoice extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Vibrative Voice. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Valkyrien Skies.")
        public ValkyrienSkies valkyrien_skies = new ValkyrienSkies();

        public static class ValkyrienSkies extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Valkyrien Skies. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Create.")
        public Create create = new Create();

        public static class Create extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Create. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency CC: Tweaked.")
        public CCTweaked cc_tweaked = new CCTweaked();

        public static class CCTweaked extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for CC: Tweaked. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Etched.")
        public Etched etched = new Etched();

        public static class Etched extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Etched. Defaults to true.")
            public Boolean enabled = true;

            @LexiconEntry(comment = "When true, enabled the mixin patch fixing the 'dual-download' issue. Defaults to true.")
            public Boolean streamPatch = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency AudioPlayer.")
        public AudioPlayer audioplayer = new AudioPlayer();

        public static class AudioPlayer extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for AudioPlayer. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Sable/Create Aeronautics.")
        public Sable sable = new Sable();

        public static class Sable extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Sable. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Create: Cosmonautics.")
        public Cosmonautics cosmonautics = new Cosmonautics();

        public static class Cosmonautics extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Create: Cosmonautics. Defaults to true.")
            public Boolean enabled = true;

            @LexiconEntry(comment = "When true, transmissions between dimensions that Cosmonautics knows as celestial bodies are costed by their real distance in the orbital frame rather than the flat cross-dimensional penalty. Talking to the moon then gets easier near approach and harder at conjunction. Defaults to true.")
            public Boolean orbitalDistance = true;

            @LexiconEntry(comment = "How many blocks of transmission distance one metre of real orbital separation is worth. Orbital distances are astronomical, so this scales them down to something a radio can plausibly cross. Defaults to 0.001.")
            public Double distanceScale = 0.001d;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        @LexiconPage(comment = "These are the configurations for the optional dependency Curios.")
        public Curios curios = new Curios();

        public static class Curios extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Curios. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }

        //----

        @LexiconPage(comment = "These are the configurations for the optional dependency Trinkets.")
        public Trinkets trinkets = new Trinkets();

        public static class Trinkets extends LexiconPageData implements CompatibilityInstance.CompatibilityConfig {
            @LexiconEntry(comment = "When false, removes compatibility for Trinkets. Defaults to true.")
            public Boolean enabled = true;

            @Override
            public boolean isEnabled() { return enabled; }
        }
    }
}