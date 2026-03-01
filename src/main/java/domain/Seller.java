package domain;

import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.persistence.*;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlID;
import javax.xml.bind.annotation.XmlIDREF;

@XmlAccessorType(XmlAccessType.FIELD)
@Entity
public class Seller implements Serializable {
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@XmlID
	@Id 
	private String email;
	private String name; 
	private String pass;
	@XmlIDREF
	@OneToMany(fetch=FetchType.EAGER, cascade=CascadeType.PERSIST)
	private List<Sale> sales=new ArrayList<Sale>();

	
	@XmlIDREF
	@OneToMany(fetch=FetchType.EAGER, cascade=CascadeType.PERSIST)
	private List<Sale> favorite=new ArrayList<Sale>();
	
	@XmlIDREF
	@OneToMany(fetch=FetchType.EAGER, cascade=CascadeType.PERSIST)
	private List<Sale> purchasedSales=new ArrayList<Sale>();
	
	public Seller() {
		super();
		this.sales = new ArrayList<Sale>();
	    this.favorite = new ArrayList<Sale>();
	    this.purchasedSales = new ArrayList<Sale>();
	}

	public Seller(String email, String name, String pass) {
		this.email = email;
		this.name = name;
		this.pass = pass;
		this.sales = new ArrayList<Sale>();
	    this.favorite = new ArrayList<Sale>();
	    this.purchasedSales = new ArrayList<Sale>();
	}
	
	
	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}
	
	public List<Sale> getSales() {
	    if (this.sales == null) {
	        this.sales = new ArrayList<Sale>();
	    }
	    return this.sales;
	}
	
	
	public String toString(){
		return email+";"+name+sales;
	}
	
	/**
	 * This method creates/adds a sale to a seller
	 * 
	 * @param title of the sale
	 * @param description of the sale
	 * @param status 
	 * @param selling price
	 * @param publicationDate
	 * @return Sale
	 */
	
	


	public Sale addSale(String title, String description, int status, float price,  Date pubDate, File file)  {
		
		if (this.sales == null) {
	        this.sales = new ArrayList<Sale>();
	    }
	    Sale s = new Sale(title, description, status, price, pubDate, file, this);
	    this.sales.add(s);
	    return s;
	}
	
	
	/**
	 * This method checks if the ride already exists for that driver
	 * 
	 * @param from the origin location 
	 * @param to the destination location 
	 * @param date the date of the ride 
	 * @return true if the ride exists and false in other case
	 */
	public boolean doesSaleExist(String title)  {	
	    if (this.sales == null) {
	        this.sales = new ArrayList<Sale>();
	        return false;
	    }
	    
	    for (int i = 0; i < this.sales.size(); i++) {
	        Sale s = this.sales.get(i);
	        if (s != null && s.getTitle() != null && s.getTitle().equals(title)) {
	            return true;
	        }
	    }
	    return false;
	}
	
	public void addFavorite(Sale sale) {
		if (this.favorite == null) {
	        this.favorite = new ArrayList<Sale>();
	    }
	    if (!favorite.contains(sale)) {
	        favorite.add(sale);
	    }
	}

	public List<Sale> getFavorites() {
		if (this.favorite == null) {
	        this.favorite = new ArrayList<Sale>();
	    }
	    return favorite;
	}
	
	public List<Sale> getPurchasedSales() {
        if (this.purchasedSales == null) this.purchasedSales = new ArrayList<Sale>();
        return purchasedSales;
    }

    public void addPurchasedSale(Sale sale) {
        this.getPurchasedSales().add(sale);
    }
		
	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Seller other = (Seller) obj;
		if (email != other.email)
			return false;
		return true;
	}

	
}
