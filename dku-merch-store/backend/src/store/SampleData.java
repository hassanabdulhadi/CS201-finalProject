package store;

import datastructures.MyArrayList;
import model.CartItem;
import model.Category;
import model.GiftSet;
import model.Product;

/**
 * SampleData - the store's products, taken from the DKU Store product catalogue
 * ("DKU Store · Product Catalog"). Every product, product code, price, colour, size and
 * gift set below appears in that catalogue; photos are in frontend/images/products/.
 *
 * No database: everything is created here when the server starts.
 * To add a product, copy one of the item(...) blocks, change the values, and add a photo named
 * images/products/<id>.jpg.
 */
public class SampleData {

    // The four collections of the printed catalogue (shown on each product page)
    private static final String CAMPUS_LIFE = "Campus Life";
    private static final String STUDY_WORK = "Study & Work";
    private static final String APPAREL = "Apparel & Accessories";
    private static final String HOME_LIVING = "Home & Living";

    // Size ranges used by several garments
    private static final String[] S_TO_3XL = {"S", "M", "L", "XL", "2XL", "3XL"};
    private static final String[] S_TO_2XL = {"S", "M", "L", "XL", "2XL"};
    private static final String[] M_TO_3XL = {"M", "L", "XL", "2XL", "3XL"};

    // Size charts from the catalogue, in centimetres. "Body weight*" rows are copied as printed:
    // the catalogue does not give a unit for them.
    private static final String[][] TEE_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL", "3XL"},
            {"Shoulder", "40.5", "43.5", "46.5", "49.5", "52.5", "54.5"},
            {"Chest", "88", "94", "100", "106", "112", "118"},
            {"Length", "64", "67", "70", "73", "75", "77"},
            {"Sleeve", "18.8", "19.4", "20", "20.6", "21.2", "21.8"},
            {"Body height", "155-165", "165-170", "170-175", "175-180", "180-185", "185-190"},
            {"Body weight*", "90-110", "110-125", "125-140", "140-155", "155-170", "170-190"},
    };
    private static final String[][] POLO_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL", "3XL"},
            {"Shoulder", "44", "45", "46", "47", "48", "49"},
            {"Chest", "98", "102", "106", "110", "114", "118"},
            {"Length", "65", "67", "69", "71", "73", "75"},
            {"Sleeve", "19", "20", "21", "22", "23", "24"},
            {"Body height", "160-170", "165-175", "170-180", "175-185", "180-190", "185-195"},
            {"Body weight*", "90-110", "110-120", "120-140", "140-160", "160-180", "180-200"},
    };
    private static final String[][] WOOL_CHART = {
            {"Size", "2XS", "XS", "S", "M", "L", "XL", "2XL", "3XL"},
            {"Body height", "160", "165", "170", "175", "180", "185", "190", "195"},
            {"Length", "62", "64", "66", "68", "70", "72", "74", "76"},
            {"Chest", "94", "98", "102", "106", "110", "114", "118", "122"},
            {"Shoulder", "37", "38.5", "40", "41.5", "43", "44.5", "46", "47.5"},
            {"Sleeve", "57", "58.5", "60", "61.5", "63", "64.5", "66", "67.5"},
    };
    private static final String[][] ZIP_CHART = {
            {"Size", "2XS", "XS", "S", "M", "L", "XL", "2XL", "3XL", "4XL"},
            {"Body height", "160", "165", "170", "175", "180", "185", "190", "195", "-"},
            {"Length", "63", "65.5", "68", "70.5", "73", "75.5", "78", "80.5", "83"},
            {"Chest", "102", "106", "112", "118", "124", "130", "136", "142", "148"},
            {"Shoulder", "44", "46", "48", "50", "52", "54", "56", "58", "60"},
            {"Sleeve", "56", "58", "60", "62", "64", "66", "68", "70", "72"},
    };
    private static final String[][] HOODIE_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL", "3XL"},
            {"Shoulder", "41.2", "42.4", "43.6", "44.8", "46", "47.2"},
            {"Chest", "50", "52", "54", "56", "58", "60"},
            {"Length", "64", "66", "68", "70", "72", "74"},
            {"Sleeve", "60", "61", "62", "63", "64", "65"},
            {"Bottom width", "78.6", "82.2", "85.8", "89.4", "93", "96.6"},
            {"Body height", "160", "165", "170", "175", "180", "185"},
            {"Body weight (kg)", "55-60", "60-65", "65-70", "70-75", "75-80", "80-85"},
    };
    private static final String[][] CREW_CHART = {
            {"Size", "M", "L", "XL", "2XL", "3XL"},
            {"Body height", "165", "170", "175", "180", "185"},
            {"Length", "68", "70", "72", "74", "76"},
            {"Chest", "54.5", "57", "59.5", "62", "64.5"},
            {"Shoulder", "54.5", "57", "59.5", "62", "64.5"},
            {"Sleeve", "55", "56.5", "58", "59", "60"},
            {"Bottom width", "90", "95", "99", "104", "109"},
    };
    private static final String[][] JACKET_LIGHT_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL", "3XL"},
            {"Sleeve", "72", "74", "76", "78", "80", "82"},
            {"Chest", "104", "108", "112", "116", "120", "124"},
            {"Length", "64", "66", "68", "70", "72", "74"},
    };
    private static final String[][] JACKET_THICK_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL", "3XL"},
            {"Length", "66", "68", "70", "72", "74", "76"},
            {"Chest", "106", "110", "114", "118", "122", "126"},
            {"Bottom width", "100", "104", "108", "112", "116", "120"},
            {"Body height", "160-170", "165-175", "170-180", "175-185", "180-190", "185-195"},
            {"Body weight*", "90-110", "110-130", "130-145", "145-165", "165-185", "185-205"},
    };
    private static final String[][] OPEN_HOODIE_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL"},
            {"Shoulder", "52", "54", "56", "58", "60"},
            {"Chest", "114", "118", "122", "126", "130"},
            {"Length", "64", "66", "68", "70", "72"},
            {"Sleeve", "55.5", "56.5", "57.5", "58.5", "59.5"},
            {"Body height", "160-168", "165-173", "170-178", "175-183", "180-185"},
            {"Body weight*", "90-115", "115-135", "135-145", "145-160", "160-186"},
    };
    private static final String[][] VEST_CHART = {
            {"Size", "S", "M", "L", "XL", "2XL"},
            {"Shoulder", "40", "41.5", "43", "44.5", "46"},
            {"Chest", "106", "110", "114", "118", "122"},
            {"Length", "60", "62", "64", "66", "68"},
            {"Body height", "155-160", "160-165", "165-170", "170-175", "175-180"},
            {"Body weight (kg)", "50-55", "55-60", "60-65", "65-70", "70-75"},
    };

    private static ProductCatalog catalog;

    public static void load(ProductCatalog target) {
        catalog = target;
        catalog.addCategory(new Category("apparel", "Apparel", "Tees, hoodies and outerwear in DKU blue, white and grey", "images/campus/apparel.jpg"));
        catalog.addCategory(new Category("accessories", "Accessories", "Caps, scarves, lanyards and everyday carry", "images/campus/campus-life.jpg"));
        catalog.addCategory(new Category("bags", "Bags", "Totes, backpacks and travel pouches", "images/campus/cover.jpg"));
        catalog.addCategory(new Category("stationery", "Stationery", "Notebooks, pens and desk essentials", "images/campus/study-work.jpg"));
        catalog.addCategory(new Category("keepsakes", "Keepsakes & Gifts", "Magnets, bears and campus souvenirs", "images/campus/gifts.jpg"));
        catalog.addCategory(new Category("home", "Home & Drinkware", "Bottles, mugs and bedding for residence life", "images/campus/home-1.jpg"));

        // ---------- Apparel ----------
        item("classic-t-shirt", "21-00010", "Classic T-shirt", "apparel", 95, APPAREL,
                "The everyday DKU tee, with a large arched DUKE KUNSHAN wordmark across the chest.")
                .colors("White", "Blue").sizes(S_TO_3XL).chart(TEE_CHART).feature().add();
        item("triangle-logo-t-shirt", "21-00001", "Triangle-logo T-shirt", "apparel", 95, APPAREL,
                "A clean short-sleeve tee with the small DKU triangle emblem and wordmark on the left chest.")
                .colors("White", "Blue").sizes(S_TO_3XL).chart(TEE_CHART).add();
        item("kelme-sports-t-shirt", "21-00001", "KELME Sports T-shirt", "apparel", 129, APPAREL,
                "A white sports tee made with KELME, carrying the DKU emblem and the KELME logo.")
                .colors("White").sizes("2XS", "XS", "S", "M", "L", "XL", "2XL", "3XL", "4XL", "5XL").add();
        item("short-sleeve-polo", "21-00014", "Short-sleeve Polo", "apparel", 98, APPAREL,
                "A short-sleeve polo with a discreet DKU mark on the chest, smart enough for events and office days.")
                .colors("Grey", "Green").sizes(S_TO_3XL).chart(POLO_CHART).add();
        item("embroidered-hoodie", "21-00017", "Embroidered Hoodie", "apparel", 165, APPAREL,
                "A grey pullover hoodie with an embroidered DUKE KUNSHAN wordmark across the chest.")
                .colors("Grey").sizes(S_TO_3XL).chart(HOODIE_CHART).markNew().feature().add();
        item("pocket-hoodie", "21-00006", "Pocket Hoodie", "apparel", 155, APPAREL,
                "A pullover hoodie with a front pocket and a bold DUKE KUNSHAN print.")
                .sizes(S_TO_3XL).chart(HOODIE_CHART).add();
        item("triangle-logo-pocket-hoodie", "21-00002", "Triangle-logo Pocket Hoodie", "apparel", 136, APPAREL,
                "A pullover hoodie with a front pocket and the small triangle emblem on the chest. The catalogue lists sizes M and 2XL.")
                .colors("White", "Blue").sizes("M", "2XL").chart(HOODIE_CHART).add();
        item("hoodie-without-pocket", "21-00008", "Hoodie without Pocket", "apparel", 155, APPAREL,
                "A pocketless pullover hoodie with an arched DUKE KUNSHAN UNIVERSITY print.")
                .colors("White", "Blue").sizes(S_TO_3XL).chart(HOODIE_CHART).add();
        item("grey-open-front-hoodie", "21-00015", "Grey Open-front Hoodie", "apparel", 209, APPAREL,
                "A grey zip-front hoodie with a small DKU mark on the chest.")
                .colors("Grey").sizes(S_TO_2XL).chart(OPEN_HOODIE_CHART).markNew().add();
        item("zip-up-hoodie", "21-00012", "Zip-up Hoodie", "apparel", 239, APPAREL,
                "A navy zip-up hoodie with a DUKE print, offered in an extended size range.")
                .sizes("2XS", "XS", "S", "M", "L", "XL", "2XL", "3XL", "4XL").chart(ZIP_CHART).add();
        item("crewneck-sweatshirt", "21-00005", "Crewneck Sweatshirt", "apparel", 106, APPAREL,
                "A classic crewneck sweatshirt with an arched DUKE wordmark.")
                .colors("White", "Blue", "Grey").sizes(M_TO_3XL).chart(CREW_CHART).add();
        item("wool-sweater", "21-00013", "Wool Sweater", "apparel", 469, APPAREL,
                "A navy wool sweater with a small DKU detail, a warm layer for Kunshan winters.")
                .sizes("2XS", "XS", "S", "M", "L", "XL", "2XL", "3XL").chart(WOOL_CHART).add();
        item("heavyweight-down-vest", "21-00016", "Heavyweight Down Vest", "apparel", 269, APPAREL,
                "A heavyweight hooded down vest in white.")
                .colors("White").sizes(S_TO_2XL).chart(VEST_CHART).markNew().add();
        item("outdoor-jacket-light", "21-00004", "Outdoor Jacket (Light)", "apparel", 309, APPAREL,
                "A lightweight navy outdoor jacket with a hood. The catalogue lists sizes S and 3XL.")
                .sizes("S", "3XL").chart(JACKET_LIGHT_CHART).add();
        item("outdoor-jacket-thick", "21-00003", "Outdoor Jacket (Thick)", "apparel", 420, APPAREL,
                "A thicker hooded outdoor jacket in light blue for colder, wetter days.")
                .sizes(S_TO_3XL).chart(JACKET_THICK_CHART).add();

        // ---------- Accessories ----------
        item("baseball-cap", "23-00001", "Baseball Cap", "accessories", 85, APPAREL,
                "A structured baseball cap with large DKU lettering on the front.")
                .colors("Black", "Blue").feature().add();
        item("foldable-bucket-hat", "23-00004", "Foldable Bucket Hat", "accessories", 46, APPAREL,
                "A navy bucket hat with a chin cord that folds into its own small pouch.")
                .add();
        item("tie", "24-00001", "Tie", "accessories", 150, APPAREL,
                "A green patterned tie with a DKU detail, for formal occasions.")
                .add();
        item("silk-scarf", "24-00002", "Silk Scarf", "accessories", 260, APPAREL,
                "A square silk scarf with a teal geometric pattern.")
                .add();
        item("eco-material-scarf", "24-00003", "Eco-material Scarf", "accessories", 36, APPAREL,
                "A square scarf made from eco-friendly material, with a geometric pattern in teal and white.")
                .add();
        item("classic-lanyard", "35-00001", "Classic Lanyard", "accessories", 15, CAMPUS_LIFE,
                "A blue lanyard printed with DUKE KUNSHAN UNIVERSITY.")
                .add();
        item("woven-lanyard", "35-00003", "Woven Lanyard", "accessories", 15, CAMPUS_LIFE,
                "A woven lanyard with a repeating DKU pattern.")
                .add();
        item("retractable-lanyard", "35-00002", "Retractable Lanyard", "accessories", 16, CAMPUS_LIFE,
                "A lanyard with a retractable clip, handy for a campus card.")
                .colors("Green", "Blue").add();
        item("card-holder", "44-00003", "Card Holder", "accessories", 15.5, CAMPUS_LIFE,
                "A blue card holder with the DKU emblem, in a landscape or portrait layout.")
                .options("Layout", "Landscape", "Portrait").add();
        item("lanyard-badge-holder-set", "44-00005", "Lanyard Badge Holder Set", "accessories", 39, CAMPUS_LIFE,
                "A denim-look card holder paired with a matching lanyard.")
                .markNew().add();
        item("passport-holder", "44-00004", "Passport Holder", "accessories", 49, CAMPUS_LIFE,
                "A grey-green passport holder with an elastic band and a DUKE KUNSHAN UNIVERSITY mark.")
                .add();
        item("phone-ring-holder", "55-00001", "Phone Ring Holder", "accessories", 5, CAMPUS_LIFE,
                "A stick-on phone ring holder with the DKU emblem.")
                .add();
        item("reflective-slap-band", "79-00001", "Reflective Slap Band", "accessories", 9.5, CAMPUS_LIFE,
                "A reflective slap band printed with DUKE KUNSHAN UNIVERSITY, for evening runs and rides.")
                .colors("Green", "Blue").add();
        item("folding-umbrella", "62-00002", "Folding Umbrella", "accessories", 45, CAMPUS_LIFE,
                "A compact folding umbrella in DKU blue.")
                .add();
        item("long-umbrella", "62-00001", "Long Umbrella", "accessories", 82, CAMPUS_LIFE,
                "A full-size long umbrella in DKU blue.")
                .add();

        // ---------- Bags ----------
        item("canvas-bag-south-tower", "42-00004", "Canvas Bag (South Tower)", "bags", 68, CAMPUS_LIFE,
                "A canvas tote with blue handles and an illustration of DKU's South Tower.")
                .feature().add();
        item("canvas-bag", "42-00003", "Canvas Bag", "bags", 35, CAMPUS_LIFE,
                "A simple canvas tote with a DUKE KUNSHAN wordmark.")
                .colors("White", "Blue").add();
        item("denim-blue-tote", "42-00005", "Denim-blue Tote", "bags", 68, CAMPUS_LIFE,
                "A denim-blue tote with contrast handles and a DKU print.")
                .add();
        item("foldable-nylon-bag", "42-00006", "Foldable Nylon Bag", "bags", 22, CAMPUS_LIFE,
                "A light nylon shopping bag that folds into a small pouch.")
                .add();
        item("reusable-bag", "42-00008", "Reusable Bag", "bags", 1, CAMPUS_LIFE,
                "A reusable carrier bag from the DKU Store.")
                .add();
        item("casual-backpack", "41-00002", "Casual Backpack", "bags", 186, CAMPUS_LIFE,
                "A roll-top backpack in grey and navy.")
                .add();
        item("sports-backpack", "74-00001", "Sports Backpack", "bags", 40, CAMPUS_LIFE,
                "A drawstring sports backpack printed with the DKU emblem.")
                .add();
        item("laptop-bag", "44-00001", "Laptop Bag", "bags", 72, CAMPUS_LIFE,
                "A padded laptop sleeve in a textured blue finish.")
                .add();
        item("toiletry-bag", "49-00002", "Toiletry Bag", "bags", 60, CAMPUS_LIFE,
                "A mint-green toiletry bag with a DUKE KUNSHAN UNIVERSITY print.")
                .add();
        item("picnic-mat-bag", "49-00001", "Picnic Mat Bag", "bags", 85, CAMPUS_LIFE,
                "A picnic mat that packs into its own carry bag, printed with colourful DUKE KUNSHAN lettering.")
                .add();
        item("paper-gift-bag", "42-00001", "Paper Gift Bag", "bags", 9.5, CAMPUS_LIFE,
                "A DKU paper gift bag in two sizes.")
                .priceUpTo(11).options("Size", new String[] {"Small", "Large"}, 9.5, 11).add();

        // ---------- Stationery ----------
        item("hardcover-notebook", "12-00003", "Hardcover Notebook", "stationery", 34, STUDY_WORK,
                "A hardcover notebook with an elastic closure and a campus building illustration on the cover.")
                .colors("Blue", "Green").feature().add();
        item("softcover-notebook", "12-00002", "Softcover Notebook", "stationery", 33, STUDY_WORK,
                "A softcover notebook with a ribbon bookmark.")
                .colors("Blue", "Green").add();
        item("a6-notebook", "12-00005", "A6 Notebook", "stationery", 22, STUDY_WORK,
                "A pocket-size A6 notebook.")
                .colors("Blue", "Green").morePhotos(1).markNew().add();
        item("lab-notebook", "12-00001", "Lab Notebook", "stationery", 23, STUDY_WORK,
                "A black lab notebook in a light or a thick edition.")
                .priceUpTo(39).options("Edition", new String[] {"Light", "Thick"}, 23, 39).add();
        item("classic-pen", "11-00001", "Classic Pen", "stationery", 5.5, STUDY_WORK,
                "A DKU ballpoint pen.")
                .colors("Blue", "Green").add();
        item("white-pen", "11-00002", "White Pen", "stationery", 7.5, STUDY_WORK,
                "A white pen with a DKU print.")
                .add();
        item("gel-pen", "11-00004", "Gel Pen", "stationery", 5.5, STUDY_WORK,
                "A DKU gel pen.")
                .markNew().add();
        item("erasable-pen-set", "11-00003", "Erasable Pen Set", "stationery", 49, STUDY_WORK,
                "A pair of erasable pens in a DKU gift box.")
                .add();
        item("bookmark-set", "16-00001", "Bookmark Set", "stationery", 22, STUDY_WORK,
                "A set of patterned DKU bookmarks.")
                .add();
        item("campus-map-mouse-pad", "54-00002", "Campus Map Mouse Pad", "stationery", 22, STUDY_WORK,
                "A mouse pad printed with an illustrated map of the DKU campus.")
                .add();
        item("classic-mouse-pad", "54-00001", "Classic Mouse Pad", "stationery", 11, STUDY_WORK,
                "A blue mouse pad with the DKU emblem.")
                .add();
        item("premium-stationery-gift-set", "84-00001", "Premium Stationery Gift Set", "stationery", 320, STUDY_WORK,
                "A boxed gift set with a notebook and a pen.")
                .add();
        item("classic-stationery-gift-set", "84-00003", "Classic Stationery Gift Set", "stationery", 78, STUDY_WORK,
                "A boxed notebook and pen set.")
                .colors("Green", "Blue").add();
        item("envelope", "13-00001", "Envelope", "stationery", 1.1, STUDY_WORK,
                "A DKU envelope.")
                .add();
        item("l-shaped-folder", "13-00003", "L-shaped Folder", "stationery", 2, STUDY_WORK,
                "An L-shaped document folder with a photograph of the campus.")
                .markNew().add();
        item("zippered-document-bag", "13-00002", "Zippered Document Bag", "stationery", 6, STUDY_WORK,
                "A clear zippered document bag.")
                .markNew().add();
        item("travel-adapter", "59-00001", "Travel Adapter", "stationery", 135, STUDY_WORK,
                "A universal travel adapter with several charging ports.")
                .add();

        // ---------- Keepsakes & Gifts ----------
        item("classic-teddy-bear", "91-00001", "Classic Teddy Bear", "keepsakes", 50, CAMPUS_LIFE,
                "A plush teddy bear wearing a blue DUKE KUNSHAN T-shirt.")
                .feature().add();
        item("hoodie-teddy-bear", "91-00002", "Hoodie Teddy Bear", "keepsakes", 60, CAMPUS_LIFE,
                "A plush teddy bear wearing a grey DKU hoodie.")
                .add();
        item("teddy-bear-keyring", "91-00003", "Teddy Bear Keyring", "keepsakes", 35, CAMPUS_LIFE,
                "A small plush bear keyring in a blue DKU T-shirt.")
                .add();
        item("bear-keychain-pink-limited", "91-00004", "Bear Keychain (Pink Limited)", "keepsakes", 55, CAMPUS_LIFE,
                "A limited-edition plush bear keychain.")
                .markNew().add();
        item("four-seasons-magnet-set", "33-00006", "Four Seasons Magnet Set", "keepsakes", 66, CAMPUS_LIFE,
                "A boxed set of four fridge magnets showing the campus in spring, summer, autumn and winter.")
                .feature().add();
        item("four-seasons-magnet-single", "33-00007", "Four Seasons Magnet (Single)", "keepsakes", 16, CAMPUS_LIFE,
                "One magnet from the Four Seasons series.")
                .options("Season", "Spring", "Summer", "Autumn", "Winter").add();
        item("south-tower-magnet", "33-00003", "South Tower Magnet", "keepsakes", 7, CAMPUS_LIFE,
                "A fridge magnet in the shape of DKU's South Tower.")
                .add();
        item("heart-magnet", "33-00001", "Heart Magnet", "keepsakes", 7, CAMPUS_LIFE,
                "An I love DUKE KUNSHAN fridge magnet.")
                .colors("White", "Blue").add();
        item("dku-magnet", "33-00002", "DKU Magnet", "keepsakes", 7, CAMPUS_LIFE,
                "A fridge magnet with the DUKE KUNSHAN wordmark.")
                .colors("White", "Blue").add();
        item("water-pavilion-scented-tag", "39-00001", "Water Pavilion Scented Tag", "keepsakes", 13, CAMPUS_LIFE,
                "A scented hanging tag shaped like the campus Water Pavilion.")
                .add();
        item("academic-building-scented-tag", "39-00002", "Academic Building Scented Tag", "keepsakes", 13, CAMPUS_LIFE,
                "A scented hanging tag shaped like a DKU academic building.")
                .add();
        item("residence-hall-scented-tag", "39-00003", "Residence Hall Scented Tag", "keepsakes", 13, CAMPUS_LIFE,
                "A scented hanging tag shaped like a DKU residence hall.")
                .add();
        item("library-scented-tag", "39-00004", "Library Scented Tag", "keepsakes", 13, CAMPUS_LIFE,
                "A scented hanging tag shaped like the DKU library.")
                .add();
        item("postcard-set", "14-00001", "Postcard Set", "keepsakes", 17, CAMPUS_LIFE,
                "A set of postcards featuring campus views.")
                .add();
        item("greeting-card", "14-00004", "Greeting Card", "keepsakes", 6, CAMPUS_LIFE,
                "A DKU greeting card in three designs.")
                .options("Design", "Design 1", "Design 2", "Design 3").add();
        item("wrapping-paper", "15-00002", "Wrapping Paper", "keepsakes", 6, CAMPUS_LIFE,
                "DKU gift wrapping paper in three designs.")
                .options("Design", "Design 1", "Design 2", "Design 3").add();
        item("classic-pin-badge", "33-00006", "Classic Pin Badge", "keepsakes", 12, CAMPUS_LIFE,
                "An enamel pin of the DKU triangle emblem, about 20 mm wide.")
                .add();
        item("pennant", "34-00001", "Pennant", "keepsakes", 60, STUDY_WORK,
                "A desk pennant with an I love DUKE KUNSHAN design.")
                .colors("Blue", "White").add();
        item("stickers", "15-00001", "Stickers", "keepsakes", 6, STUDY_WORK,
                "A sheet of DKU stickers.")
                .colors("Blue", "Clear").add();
        item("heart-car-decal", "33-00005", "Heart Car Decal", "keepsakes", 11, STUDY_WORK,
                "An I love DKU car decal.")
                .priceUpTo(12).colors("Blue", "Green").add();
        item("letter-car-decal", "33-00006", "Letter Car Decal", "keepsakes", 8, STUDY_WORK,
                "A DUKE KUNSHAN UNIVERSITY lettering car decal.")
                .priceUpTo(9).options("Layout", "Landscape", "Portrait").add();
        item("paper-fan", "81-00001", "Paper Fan", "keepsakes", 9, CAMPUS_LIFE,
                "A round paper hand fan with a campus scene.")
                .add();
        item("perfume-gift-set", "84-00002", "Perfume Gift Set", "keepsakes", 160, CAMPUS_LIFE,
                "A boxed perfume gift set.")
                .add();
        item("suzhou-embroidery-display", "34-00002", "Suzhou Embroidery Display", "keepsakes", 789, CAMPUS_LIFE,
                "A round Suzhou embroidery piece showing a DKU campus scene, on a wooden stand.")
                .add();

        // ---------- Home & Drinkware ----------
        item("thermos-insulated-bottle", "61-00005", "Thermos Insulated Bottle", "home", 259, CAMPUS_LIFE,
                "An insulated bottle made by THERMOS, in soft green or blue.")
                .colors("Green", "Blue").feature().add();
        item("non-tip-tumbler", "61-00001", "Non-tip Tumbler", "home", 160, CAMPUS_LIFE,
                "A charcoal mug with a suction base that resists tipping over, marked with the DKU emblem.")
                .add();
        item("classic-mug", "61-00002", "Classic Mug", "home", 30, CAMPUS_LIFE,
                "A navy ceramic mug with DKU artwork.")
                .add();
        item("sports-water-bottle", "75-00002", "Sports Water Bottle", "home", 50, CAMPUS_LIFE,
                "A sports water bottle in two capacities.")
                .priceUpTo(55).options("Capacity", new String[] {"650 ml, Green", "850 ml, White"}, 50, 55).add();
        item("five-piece-bedding-set", "63-00001", "Five-piece Bedding Set", "home", 440, HOME_LIVING,
                "A five-piece bedding set, available in four designs.")
                .priceUpTo(550).options("Design", "Design 1", "Design 2", "Design 3", "Design 4").add();
        item("duvet-cover", "63-00004", "Duvet Cover", "home", 173, HOME_LIVING,
                "A soft duvet cover in a choice of three colours.")
                .colors("Green", "Blue", "Purple").add();
        item("bed-sheet", "63-00005", "Bed Sheet", "home", 72, HOME_LIVING,
                "A plain white bed sheet.")
                .add();
        item("pillowcase", "63-00006", "Pillowcase", "home", 24, HOME_LIVING,
                "A white pillowcase.")
                .add();

        // ---------- Gift sets (the catalogue's "Gift Set Recommendations") ----------
        giftSet("welcome-package", "Welcome Package", "Useful keepsakes for the start of university life.",
                line("sports-water-bottle", "", "650 ml, Green"),
                line("hardcover-notebook", "Blue", ""),
                line("classic-pen", "Blue", ""),
                line("classic-pin-badge", "", ""));   // catalogue total: ¥101.5
        giftSet("for-mentors", "For Mentors", "A thoughtful gift for Teachers' Day or graduation.",
                line("softcover-notebook", "Blue", ""),
                line("classic-pen", "Blue", ""),
                line("bookmark-set", "", ""),
                line("greeting-card", "", "Design 1"));   // catalogue total: ¥66.5
        giftSet("campus-memories", "Campus Memories", "Campus-inspired keepsakes, easy to carry or send.",
                line("four-seasons-magnet-set", "", ""),
                line("teddy-bear-keyring", "", ""),
                line("water-pavilion-scented-tag", "", ""),
                line("postcard-set", "", ""));   // catalogue total: ¥131
        giftSet("official-reception", "Official Reception", "Refined, lasting gifts for formal visits and exchanges.",
                line("silk-scarf", "", ""),
                line("tie", "", ""),
                line("classic-mug", "", ""),
                line("suzhou-embroidery-display", "", ""));   // catalogue total: ¥1229
    }

    /** Starts a product. Price in yuan; the builder stores it in fen. */
    private static Builder item(String id, String code, String name, String categoryId, double price,
                                String collection, String description) {
        return new Builder(id, code, name, categoryId, price, collection, description);
    }

    /** A small builder so each product reads as a few lines instead of 18 constructor arguments. */
    private static class Builder {
        private final String id, code, name, categoryId, collection, description;
        private final int priceCents;
        private int maxPriceCents;
        private String[] colors = {};
        private String[] sizes = {};
        private String optionLabel = "";
        private String[] options = {};
        private int[] optionPrices = {};
        private String[][] chart = {};
        private int extraPhotos = 0;
        private String badge = "";
        private boolean featured = false;

        Builder(String id, String code, String name, String categoryId, double price, String collection,
                String description) {
            this.id = id;
            this.code = code;
            this.name = name;
            this.categoryId = categoryId;
            this.priceCents = toFen(price);
            this.maxPriceCents = this.priceCents;
            this.collection = collection;
            this.description = description;
        }

        /** The catalogue gives a price range (e.g. ¥8 – ¥9) without saying which option costs what. */
        Builder priceUpTo(double maxPrice) { maxPriceCents = toFen(maxPrice); return this; }
        Builder colors(String... values) { colors = values; return this; }
        Builder sizes(String... values) { sizes = values; return this; }
        Builder options(String label, String... values) { optionLabel = label; options = values; return this; }

        /** Options that each have their own catalogue price, e.g. Small ¥9.50 / Large ¥11. */
        Builder options(String label, String[] values, double... prices) {
            optionLabel = label;
            options = values;
            optionPrices = new int[prices.length];
            for (int i = 0; i < prices.length; i++) {
                optionPrices[i] = toFen(prices[i]);
            }
            return this;
        }

        Builder chart(String[][] rows) { chart = rows; return this; }
        Builder morePhotos(int count) { extraPhotos = count; return this; }
        Builder markNew() { badge = "New"; return this; }
        Builder feature() { featured = true; return this; }

        void add() {
            String[] images = new String[1 + extraPhotos];
            images[0] = "images/products/" + id + ".jpg";
            for (int i = 1; i <= extraPhotos; i++) {
                images[i] = "images/products/" + id + "-" + (i + 1) + ".jpg";
            }

            MyArrayList<String> details = new MyArrayList<>();
            details.add("Product code " + code);
            if (colors.length > 0) details.add("Colours: " + String.join(", ", colors));
            if (sizes.length > 0) details.add("Sizes: " + sizeRange(sizes));
            if (options.length > 0) details.add(optionLabel + ": " + String.join(", ", options));
            details.add("From the catalogue's " + collection + " collection");
            String[] detailArray = new String[details.size()];
            for (int i = 0; i < details.size(); i++) {
                detailArray[i] = details.get(i);
            }

            String categoryName = catalog.getCategory(categoryId).getName();
            catalog.addProduct(new Product(id, code, name, categoryId, categoryName, priceCents, maxPriceCents,
                    description, detailArray, images, colors, sizes, optionLabel, options, optionPrices, chart,
                    badge, featured));
        }
    }

    private static int toFen(double yuan) {
        return (int) Math.round(yuan * 100);
    }

    /** {"S","M","L"} -> "S to L";  {"M","2XL"} -> "M, 2XL" (only the sizes the catalogue lists). */
    private static String sizeRange(String[] sizes) {
        String order = "2XS XS S M L XL 2XL 3XL 4XL 5XL";
        String joined = String.join(" ", sizes);
        if (sizes.length > 2 && order.contains(joined)) {
            return sizes[0] + " to " + sizes[sizes.length - 1];
        }
        return String.join(", ", sizes);
    }

    /** One product inside a gift set, with its colour / option already chosen. */
    private static CartItem line(String productId, String color, String option) {
        Product product = catalog.findById(productId);
        if (product == null) {
            throw new IllegalStateException("Gift set refers to a missing product: " + productId);
        }
        if (!color.isEmpty() && !product.offersColor(color) || !option.isEmpty() && !product.offersOption(option)) {
            throw new IllegalStateException("Gift set choice not offered for " + productId);
        }
        return new CartItem(product, color, "", option, 1);
    }

    private static void giftSet(String id, String name, String description, CartItem... lines) {
        MyArrayList<CartItem> items = new MyArrayList<>();
        for (CartItem line : lines) {
            items.add(line);
        }
        catalog.addGiftSet(new GiftSet(id, name, description, items));
    }
}
