package com.garageflow.util;

import com.garageflow.model.enums.VehicleType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Ready-made lists for fast form filling: staff names and positions, car makes and models, random data. */
public final class Presets {
    /** A car model together with its usual vehicle type. */
    public record CarModel(String name, VehicleType type) {
    }

    private static final Random RANDOM = new Random();

    private static final List<String> FIRST_NAMES = List.of(
            "Daniel", "Maria", "Omar", "Lena", "Robert", "Sofia", "Alex", "Ivan", "Sergey", "Dmitry",
            "Timur", "Aziz", "Rustam", "Bobur", "Jasur", "Anna", "Olga", "Elena", "Nikolai", "Andrey",
            "Michael", "David", "James", "Emma", "Laura", "Peter", "Viktor", "Kamila", "Dilshod", "Marat");
    private static final List<String> LAST_NAMES = List.of(
            "Hughes", "Santos", "Haddad", "Fischer", "Klein", "Rossi", "Ivanov", "Petrov", "Smirnov", "Sidorov",
            "Karimov", "Rakhimov", "Yusupov", "Abdullaev", "Tursunov", "Kovalenko", "Morozov", "Volkov", "Novak",
            "Schmidt", "Miller", "Brown", "Garcia", "Silva", "Kim", "Park", "Lee", "Nazarov", "Orlov", "Popov");

    private static final List<String> MECHANIC_POSITIONS = List.of(
            "Senior Mechanic", "Mechanic", "Junior Mechanic", "Apprentice", "Diagnostic Technician",
            "Auto Electrician", "Body Shop Technician", "Tire Technician", "Engine Specialist",
            "Transmission Specialist", "Brake and Suspension Mechanic");
    private static final List<String> MANAGER_POSITIONS = List.of(
            "Workshop Manager", "Service Advisor", "Parts Manager", "Shift Supervisor", "Office Manager", "Cashier");
    private static final List<String> SPECIALTIES = List.of(
            "Engines and transmissions", "Electrical systems and diagnostics", "Brakes and suspension",
            "Tires and routine maintenance", "Air conditioning", "Body and paint", "Hybrid and electric cars",
            "Exhaust systems", "Steering", "General repair");

    private static final Map<String, List<CarModel>> MODELS = new LinkedHashMap<>();

    static {
        add("Toyota", m("Corolla", VehicleType.CAR), m("Camry", VehicleType.CAR), m("Yaris", VehicleType.CAR),
                m("RAV4", VehicleType.SUV), m("Land Cruiser", VehicleType.SUV), m("Hilux", VehicleType.TRUCK));
        add("Honda", m("Civic", VehicleType.CAR), m("Accord", VehicleType.CAR), m("Fit", VehicleType.CAR),
                m("CR-V", VehicleType.SUV), m("HR-V", VehicleType.SUV), m("CB500", VehicleType.MOTORCYCLE));
        add("Chevrolet", m("Cobalt", VehicleType.CAR), m("Lacetti", VehicleType.CAR), m("Nexia", VehicleType.CAR),
                m("Spark", VehicleType.CAR), m("Tracker", VehicleType.SUV), m("Damas", VehicleType.VAN));
        add("Hyundai", m("Solaris", VehicleType.CAR), m("Elantra", VehicleType.CAR), m("Sonata", VehicleType.CAR),
                m("Tucson", VehicleType.SUV), m("Santa Fe", VehicleType.SUV), m("Porter", VehicleType.TRUCK));
        add("Kia", m("Rio", VehicleType.CAR), m("Cerato", VehicleType.CAR), m("Optima", VehicleType.CAR),
                m("Sportage", VehicleType.SUV), m("Sorento", VehicleType.SUV), m("Carnival", VehicleType.VAN));
        add("Volkswagen", m("Golf", VehicleType.CAR), m("Passat", VehicleType.CAR), m("Polo", VehicleType.CAR),
                m("Tiguan", VehicleType.SUV), m("Touareg", VehicleType.SUV), m("Transporter", VehicleType.VAN));
        add("BMW", m("3 Series", VehicleType.CAR), m("5 Series", VehicleType.CAR), m("X3", VehicleType.SUV),
                m("X5", VehicleType.SUV), m("R 1250 GS", VehicleType.MOTORCYCLE));
        add("Mercedes-Benz", m("C-Class", VehicleType.CAR), m("E-Class", VehicleType.CAR), m("GLC", VehicleType.SUV),
                m("GLE", VehicleType.SUV), m("Sprinter", VehicleType.VAN), m("Actros", VehicleType.TRUCK));
        add("Audi", m("A3", VehicleType.CAR), m("A4", VehicleType.CAR), m("A6", VehicleType.CAR),
                m("Q5", VehicleType.SUV), m("Q7", VehicleType.SUV));
        add("Ford", m("Focus", VehicleType.CAR), m("Fiesta", VehicleType.CAR), m("Mustang", VehicleType.CAR),
                m("Kuga", VehicleType.SUV), m("Explorer", VehicleType.SUV), m("Transit", VehicleType.VAN),
                m("F-150", VehicleType.TRUCK));
        add("Nissan", m("Almera", VehicleType.CAR), m("Sentra", VehicleType.CAR), m("Qashqai", VehicleType.SUV),
                m("X-Trail", VehicleType.SUV), m("Navara", VehicleType.TRUCK));
        add("Mazda", m("Mazda3", VehicleType.CAR), m("Mazda6", VehicleType.CAR), m("CX-5", VehicleType.SUV),
                m("CX-9", VehicleType.SUV));
        add("Skoda", m("Octavia", VehicleType.CAR), m("Rapid", VehicleType.CAR), m("Superb", VehicleType.CAR),
                m("Kodiaq", VehicleType.SUV));
        add("Renault", m("Logan", VehicleType.CAR), m("Megane", VehicleType.CAR), m("Duster", VehicleType.SUV),
                m("Kangoo", VehicleType.VAN));
        add("Lada", m("Granta", VehicleType.CAR), m("Vesta", VehicleType.CAR), m("Niva", VehicleType.SUV),
                m("Largus", VehicleType.VAN));
        add("Lexus", m("IS", VehicleType.CAR), m("ES", VehicleType.CAR), m("RX", VehicleType.SUV), m("LX", VehicleType.SUV));
        add("Subaru", m("Impreza", VehicleType.CAR), m("Forester", VehicleType.SUV), m("Outback", VehicleType.SUV));
        add("Mitsubishi", m("Lancer", VehicleType.CAR), m("Outlander", VehicleType.SUV), m("L200", VehicleType.TRUCK));
        add("Volvo", m("S60", VehicleType.CAR), m("XC60", VehicleType.SUV), m("XC90", VehicleType.SUV),
                m("FH", VehicleType.TRUCK));
        add("Peugeot", m("208", VehicleType.CAR), m("308", VehicleType.CAR), m("3008", VehicleType.SUV),
                m("Partner", VehicleType.VAN));
        add("Tesla", m("Model 3", VehicleType.CAR), m("Model S", VehicleType.CAR), m("Model Y", VehicleType.SUV));
        add("Yamaha", m("MT-07", VehicleType.MOTORCYCLE), m("R6", VehicleType.MOTORCYCLE),
                m("Tenere 700", VehicleType.MOTORCYCLE));
        add("Kawasaki", m("Ninja 400", VehicleType.MOTORCYCLE), m("Z650", VehicleType.MOTORCYCLE));
        add("MAN", m("TGX", VehicleType.TRUCK), m("TGS", VehicleType.TRUCK));
        add("Isuzu", m("D-Max", VehicleType.TRUCK), m("NPR", VehicleType.TRUCK));
    }

    private static final String VIN_CHARS = "ABCDEFGHJKLMNPRSTUVWXYZ0123456789";
    private static final String PLATE_LETTERS = "ABCEHKMOPTXY";

    private Presets() {
    }

    private static CarModel m(String name, VehicleType type) {
        return new CarModel(name, type);
    }

    private static void add(String make, CarModel... models) {
        MODELS.put(make, List.of(models));
    }

    // ------------------------------------------------------------------ lists

    public static List<String> makes() {
        return new ArrayList<>(MODELS.keySet());
    }

    /** Models of the given make (case-insensitive); all models of all makes when the make is unknown. */
    public static List<String> modelNames(String make) {
        List<CarModel> list = modelsOf(make);
        if (list != null) {
            return list.stream().map(CarModel::name).toList();
        }
        return MODELS.values().stream().flatMap(List::stream).map(CarModel::name).distinct().sorted().toList();
    }

    /** @return the type of a known make/model pair, or null */
    public static VehicleType typeOf(String make, String model) {
        List<CarModel> list = modelsOf(make);
        if (list == null || model == null) {
            return null;
        }
        return list.stream().filter(c -> c.name().equalsIgnoreCase(model.trim()))
                .map(CarModel::type).findFirst().orElse(null);
    }

    public static List<String> mechanicPositions() {
        return MECHANIC_POSITIONS;
    }

    public static List<String> managerPositions() {
        return MANAGER_POSITIONS;
    }

    public static List<String> specialties() {
        return SPECIALTIES;
    }

    /** A selection of ready names (for the drop-down of the name field). */
    public static List<String> sampleNames() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < FIRST_NAMES.size(); i++) {
            names.add(FIRST_NAMES.get(i) + " " + LAST_NAMES.get(i));
        }
        return names;
    }

    // ----------------------------------------------------------------- random

    public static String randomName() {
        return pick(FIRST_NAMES) + " " + pick(LAST_NAMES);
    }

    public static String randomMake() {
        return pick(makes());
    }

    public static CarModel randomModel(String make) {
        List<CarModel> list = modelsOf(make);
        return list == null ? null : list.get(RANDOM.nextInt(list.size()));
    }

    /** Phone in a format accepted by the validation, e.g. +1 555 041 7382. */
    public static String randomPhone() {
        return String.format("+1 555 %03d %04d", RANDOM.nextInt(1000), RANDOM.nextInt(10_000));
    }

    public static String emailFor(String fullName) {
        String local = fullName.toLowerCase().trim().replaceAll("[^a-z0-9]+", ".").replaceAll("^\\.|\\.$", "");
        return (local.isEmpty() ? "employee" : local) + "@garageflow.example";
    }

    public static String randomPlate() {
        return "" + letter() + letter() + " " + (100 + RANDOM.nextInt(900)) + " " + letter() + letter();
    }

    public static String randomVin() {
        StringBuilder vin = new StringBuilder(17);
        for (int i = 0; i < 17; i++) {
            vin.append(VIN_CHARS.charAt(RANDOM.nextInt(VIN_CHARS.length())));
        }
        return vin.toString();
    }

    public static int randomYear(int currentYear) {
        return currentYear - RANDOM.nextInt(16);
    }

    public static int randomMileage() {
        return 5_000 + RANDOM.nextInt(250) * 1_000;
    }

    public static <T> T pick(List<T> list) {
        return list.get(RANDOM.nextInt(list.size()));
    }

    private static char letter() {
        return PLATE_LETTERS.charAt(RANDOM.nextInt(PLATE_LETTERS.length()));
    }

    private static List<CarModel> modelsOf(String make) {
        if (make == null) {
            return null;
        }
        for (Map.Entry<String, List<CarModel>> entry : MODELS.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(make.trim())) {
                return entry.getValue();
            }
        }
        return null;
    }
}
