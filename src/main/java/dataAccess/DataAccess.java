package dataAccess;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javax.imageio.ImageIO;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.persistence.TypedQuery;

import configuration.ConfigXML;
import configuration.UtilDate;
import domain.Seller;
import domain.Sale;
import exceptions.FileNotUploadedException;
import exceptions.MustBeLaterThanTodayException;
import exceptions.SaleAlreadyExistException;

public class DataAccess {
    private EntityManager db;
    private EntityManagerFactory emf;
    private static final int baseSize = 160;
    private static final String basePath = "src/main/resources/images/";
    private boolean initializeDB = false;
    ConfigXML c = ConfigXML.getInstance();

    
    /**
     * It implements the data access to the objectDb database
     */
    public DataAccess() {
        if (initializeDB) {
            String fileName = c.getDbFilename();
            File fileToDelete = new File(fileName);
            if (fileToDelete.delete()) {
                File fileToDeleteTemp = new File(fileName + "$");
                fileToDeleteTemp.delete();
            }
        }
        open(); 
        if (initializeDB) initializeDB();
        System.out.println("DataAccess created and OPEN");
    }
    
    
    /**
	 * This method  initializes the database with some products and sellers.
	 * This method is invoked by the business logic (constructor of BLFacadeImplementation) when the option "initialize" is declared in the tag dataBaseOpenMode of resources/config.xml file
	 */	
	public void initializeDB(){
		
		db.getTransaction().begin();

		try { 
	       
		    //Create sellers 
			Seller seller1=new Seller("seller1@gmail.com","Aitor Fernandez","aurrera");
			Seller seller2=new Seller("seller2@gmail.com","Ane Gaztañaga","aurrera");
			Seller seller3=new Seller("seller3@gmail.com","Test Seller","aurrera");

			
			//Create products
			Date today = UtilDate.trim(new Date());
		
			
			seller1.addSale("futbol baloia", "oso polita, gutxi erabilita", 2, 10,  today, null);
			seller1.addSale("salomon mendiko botak", "44 zenbakia, 3 ateraldi",2,  20,  today, null);
			seller1.addSale("samsung 42\" telebista", "berria, erabili gabe", 1, 175,  today, null);


			seller2.addSale("imac 27", "7 urte, dena ondo dabil", 1, 200,today, null);
			seller2.addSale("iphone 17", "oso gutxi erabilita", 2, 400, today, null);
			seller2.addSale("orbea mendiko bizikleta", "29\" 10 urte, mantenua behar du", 3,225, today, null);
			seller2.addSale("polar kilor erlojua", "Vantage M, ondo dago", 3, 30, today, null);

			seller3.addSale("sukaldeko mahaia", "1.8*0.8, 4 aulkiekin. Prezio finkoa", 3,45, today, null);

			
			db.persist(seller1);
			db.persist(seller2);
			db.persist(seller3);

	
			db.getTransaction().commit();
			System.out.println("Db initialized");
		}
		catch (Exception e){
			e.printStackTrace();
		}
	}
	
	
	/**
     * Datu-basearekiko konexioa irekitzen du.
     * EntityManagerFactory-a konfiguratzen du datu-basea lokala edo urrunekoa den arabera.
     */
    public void open() {
        String fileName = c.getDbFilename();
        if (c.isDatabaseLocal()) {
            emf = Persistence.createEntityManagerFactory("objectdb:" + fileName);
            db = emf.createEntityManager();
        } else {
            Map<String, String> properties = new HashMap<String, String>();
            properties.put("javax.persistence.jdbc.user", c.getUser());
            properties.put("javax.persistence.jdbc.password", c.getPassword());
            emf = Persistence.createEntityManagerFactory("objectdb://" + c.getDatabaseNode() + ":" + c.getDatabasePort() + "/" + fileName, properties);
            db = emf.createEntityManager();
        }
    }

    
    /**
	 * This method creates/adds a product to a seller
	 * 
	 * @param title of the product
	 * @param description of the product
	 * @param status 
	 * @param selling price
	 * @param category of a product
	 * @param publicationDate
	 * @return Product
 	 * @throws SaleAlreadyExistException if the same product already exists for the seller
	 */
    public Sale createSale(String title, String description, int status, float price, Date pubDate, String sellerEmail, File file) 
            throws FileNotUploadedException, MustBeLaterThanTodayException, SaleAlreadyExistException {
        
        if (pubDate.before(UtilDate.trim(new Date()))) {
            throw new MustBeLaterThanTodayException(ResourceBundle.getBundle("Etiquetas").getString("DataAccess.ErrorSaleMustBeLaterThanToday"));
        }
        if (file == null) throw new FileNotUploadedException("No file");

        db.getTransaction().begin();
        try {
            Seller seller = db.find(Seller.class, sellerEmail);
            if (seller == null) {
                db.getTransaction().rollback();
                return null;
            }
            if (seller.getSales() != null) seller.getSales().size();

            if (seller.doesSaleExist(title)) {
                db.getTransaction().rollback();
                throw new SaleAlreadyExistException("Sale already exists");
            }

            Sale sale = seller.addSale(title, description, status, price, pubDate, file);
            db.persist(sale);
            db.getTransaction().commit();
            return sale;
        } catch (Exception e) {
            if (db.getTransaction().isActive()) db.getTransaction().rollback();
            throw e;
        }
    }
    
    
    /**
	 * This method retrieves all the products that contain a desc text in a title
	 * 
	 * @param desc the text to search
	 * @return collection of products that contain desc in a title
	 */
    public List<Sale> getSales(String desc) { //Aldatuta hainbat errore ematen zizkigutelako
        TypedQuery<Sale> query = db.createQuery("SELECT s FROM Sale s WHERE s.title LIKE ?1", Sale.class);
        query.setParameter(1, "%" + desc + "%");
        return query.getResultList();
    }
    
    
    /**
     * Argitaratutako salmentak berreskuratzen ditu, testu bidez iragazita eta 
     * data jakin bat baino lehenagokoak direnak.
     * * @param desc Bilatu nahi den testua.
     * @param pubDate Gehienezko argitaratze data.
     * @return Argitaratutako salmenten zerrenda.
     */
    public List<Sale> getPublishedSales(String desc, Date pubDate) { //Aldatuta hainbat errore ematen zizkigutelako
        TypedQuery<Sale> query = db.createQuery(
            "SELECT s FROM Sale s WHERE s.title LIKE ?1 AND s.pubDate <= ?2 AND s.seller IS NOT NULL", 
            Sale.class
        );
        query.setParameter(1, "%" + desc + "%");
        query.setParameter(2, pubDate);
        return query.getResultList();
    }
    
    
    /**
     * Erabiltzaile baten gogokoen zerrenda lortzen du, oraindik salgai daudenak bakarrik itzuliz.
     * * @param email Erabiltzailearen posta elektronikoa.
     * @return Gogokoen zerrenda iragazia.
     */
    public List<Sale> getFavorites(String email) {
        // Ireki badaezpada
        if (db == null || !db.isOpen()) {
            System.out.println("DEBUG: DB closed in getFavorites. Reopening...");
            open(); 
        }

        List<Sale> filteredFavs = new ArrayList<Sale>();
        try { //Erroreak sahiesteko
            Seller seller = db.find(Seller.class, email);
            if (seller != null) {
                List<Sale> allFavs = seller.getFavorites();
                
                if (allFavs != null) {
                    List<Sale> copyOfFavs = new ArrayList<Sale>(allFavs);
                    
                    for (Sale s : copyOfFavs) { 
                        if (s != null && s.getSeller() != null) { //Norbait erosi badu ez du Sale hori hartzen null delako
                            filteredFavs.add(s);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error in getFavorites: " + e.getMessage());
            e.printStackTrace();
        }
        return filteredFavs;
    }
    
    
    /**
     * Salmenta bat gehitzen du erabiltzailearen gogokoen zerrendara.
     * * @param email Erabiltzailearen posta elektronikoa.
     * @param s Gehitu nahi den Sale objektua.
     */
    public void addFavorite(String email, Sale s) {
        db.getTransaction().begin();
        try {
            Seller u = db.find(Seller.class, email);
            Sale saleDB = db.find(Sale.class, s.getSaleNumber());
            if (u != null && saleDB != null) {
                if (!u.getFavorites().contains(saleDB)) {
                    u.getFavorites().add(saleDB);
                }
            }
            db.getTransaction().commit();
        } catch (Exception e) {
            if (db.getTransaction().isActive()) db.getTransaction().rollback(); //Arazoak sahiesteko aurkitu genuen trikimailua
        }
    }
    
    
    /**
     * Salmenta bat kentzen du erabiltzailearen gogokoen zerrendatik.
     * * @param email Erabiltzailearen posta elektronikoa.
     * @param s Kendu nahi den Sale objektua.
     */
    public void removeFavorite(String email, Sale s) {
        db.getTransaction().begin();
        try {
            Seller u = db.find(Seller.class, email);
            Sale saleDB = db.find(Sale.class, s.getSaleNumber());
            if (u != null && saleDB != null) u.getFavorites().remove(saleDB);
            db.getTransaction().commit();
        } catch (Exception e) {
            if (db.getTransaction().isActive()) db.getTransaction().rollback(); //Arazoak sahiesteko aurkitu genuen trikimailua
        }
    }
    
    
    /**
     * Salmenta jakin bat erabiltzailearen gogokoetan dagoen ala ez egiaztatzen du.
     * * @param email Erabiltzailearen posta elektronikoa.
     * @param s Egiaztatu nahi den salmenta.
     * @return true gogokoa bada, false bestela.
     */
    public boolean isFavorite(String email, Sale s) {
        // DB badaezpada ireki
        if (db == null || !db.isOpen()) {
            open();
        }
        
        try { //arazoak sahiesteko
            Seller u = db.find(Seller.class, email);
            if (u == null || s == null) return false;
            
            for (Sale fav : u.getFavorites()) {
                // Erreferentzia arazoak sahiesteko
                if (fav.getSaleNumber().equals(s.getSaleNumber())) {
                    return true;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    

    /**
     * Erosketa prozesua burutzen du: salmenta erosleari esleitu, gogokoetatik kendu 
     * eta salmenta "erosita" bezala markatzen du (seller = null jarriz).
     * * @param sale Erosi nahi den salmenta.
     * @param buyerEmail Eroslearen posta elektronikoa.
     */
    public void buySale(Sale sale, String buyerEmail) {
        if (!db.getTransaction().isActive()) db.getTransaction().begin();
        try {
            Seller buyer = db.find(Seller.class, buyerEmail);
            Sale s = db.find(Sale.class, sale.getSaleNumber());
            
            if (buyer != null && s != null) {

                buyer.addPurchasedSale(s);
                
                // Faboritoetik kendu
                if (buyer.getFavorites() != null) {
                    buyer.getFavorites().remove(s);
                }

                //Seller null ipini jakiteko erosita dagoela
                s.setSeller(null); 
            }

            db.getTransaction().commit();
        } catch (Exception e) {
            if (db.getTransaction().isActive()) db.getTransaction().rollback();
            throw e;
        }
    }
    
    
    /**
     * Erabiltzaile batek erositako salmenten zerrenda lortzen du.
     * * @param email Erabiltzailearen posta elektronikoa.
     * @return Erositako salmenten zerrenda.
     */
    public List<Sale> getPurchasedSales(String email) {
        // Ireki DB badaezpada
        if (db == null || !db.isOpen()) {
            System.out.println("Reabriendo base de datos en getPurchasedSales...");
            open(); 
        }

        List<Sale> purchased = new ArrayList<Sale>();
        try { //Erroreak sahiesteko
            if (!db.getTransaction().isActive()) db.getTransaction().begin();
            
            Seller u = db.find(Seller.class, email);
            if (u != null) {
                List<Sale> sales = u.getPurchasedSales();
                if (sales != null) {
                    for (Sale s : sales) {
                        purchased.add(s);
                    }
                }
            }
            
            db.getTransaction().commit();
        } catch (Exception e) {
            System.err.println("Error en getPurchasedSales: " + e.getMessage());
            if (db.getTransaction().isActive()) db.getTransaction().rollback();
        }
        return purchased;
    }

    
    /**
     * Erabiltzaile baten kredentzialak zuzenak diren egiaztatzen du.
     * * @param mail Posta elektronikoa.
     * @param pass Pasahitza.
     * @return Seller objektua zuzena bada, null bestela.
     */
    public Seller isLogged(String mail, String pass) {
        TypedQuery<Seller> query = db.createQuery("SELECT s FROM Seller s WHERE s.email=?1 AND s.pass=?2", Seller.class);
        query.setParameter(1, mail);
        query.setParameter(2, pass);
        List<Seller> list = query.getResultList();
        return list.isEmpty() ? null : list.get(0);
    }
    
    
    /**
     * Saltzaile berri bat erregistratzen du sisteman.
     * * @param mail Posta elektroniko bakarra.
     * @param log Erabiltzaile izena (login).
     * @param pass Pasahitza.
     * @return Sortutako Seller objektua.
     */
    public Seller register(String mail, String log, String pass) {
        db.getTransaction().begin();
        Seller seller = new Seller(mail, log, pass);
        try {
            db.persist(seller);
            db.getTransaction().commit();
        } catch (Exception e) {
            if (db.getTransaction().isActive()) db.getTransaction().rollback();
        }
        return seller;
    }
    
    
    /**
     * Datu-basearen konexioa eta factory-a ixten ditu.
     */
    public void close() { //Aldatuta arazoak sahiesteko
        if (db != null && db.isOpen()) {
            db.close();
            if (emf != null) emf.close();
        }
        System.out.println("DataAcess closed");
    }
    
    
    /**
     * Irudi fitxategi bat irakurtzen du diskotik eta tamaina aldatuta (reeskalatua) itzultzen du.
     * * @param fileName Irudi fitxategiaren izena.
     * @return BufferedImage reeskalatua, edo null erroren bat egonez gero.
     */
    public BufferedImage getFile(String fileName) {
        File file = new File(basePath + fileName);
        try { 
        	return rescale(ImageIO.read(file)); 
        } catch (Exception ex) { //Arazoak sahiesteko aldatua
        	return null;
        }
    }
    
    
    /**
     * Irudi baten tamaina aldatzen du baseSize parametroan definitutako neurrira (160x160).
     * * @param originalImage Jatorrizko irudia.
     * @return Tamaina aldatutako irudia.
     */
    public BufferedImage rescale(BufferedImage originalImage) {
        BufferedImage resizedImage = new BufferedImage(baseSize, baseSize, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resizedImage.createGraphics();
        g.drawImage(originalImage, 0, 0, baseSize, baseSize, null);
        g.dispose();
        return resizedImage;
    }
}