package ec.edu.espe.projectBookstore.model;

import java.util.Date;
import java.util.List;

/**
 *
 * @author Andres
 */
public class Review {

    private int id;
    private int score;
    private String comment;
    private Date date;
    private Book book;
    private Customer customer;

    public Review(int id, int score, String comment, Date date, Book book, Customer customer) {
        this.id = id;
        this.score = score;
        this.comment = comment;
        this.date = date;
        this.book = book;
        this.customer = customer;
    }

    /**
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * @param id the id to set
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * @return the score
     */
    public int getScore() {
        return score;
    }

    /**
     * @param score the score to set
     */
    public void setScore(int score) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("La puntuación debe estar entre 1 y 5 puntos");
        }
        this.score = score;
    }

    /**
     * @return the comment
     */
    public String getComment() {
        return comment;
    }

    /**
     * @param comment the comment to set
     */
    public void setComment(String comment) {
        this.comment = comment;
    }

    /**
     * @return the date
     */
    public Date getDate() {
        return date;
    }

    /**
     * @param date the date to set
     */
    public void setDate(Date date) {
        this.date = date;
    }

    /**
     * @return the book
     */
    public Book getBook() {
        return book;
    }

    /**
     * @param book the book to set
     */
    public void setBook(Book book) {
        this.book = book;
    }

    /**
     * @return the customer
     */
    public Customer getCustomer() {
        return customer;
    }

    /**
     * @param customer the customer to set
     */
    public void setCustomer(Customer customer) {
        this.customer = customer;
    }
    
    public void postReview(List<Review> reviews) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("La puntuación debe estar entre 1 y 5 puntos");
            }
        if (comment == null || comment.trim().isEmpty()) {
            throw new IllegalArgumentException("La reseña no puede estar vació");
        }
        if (book == null || customer == null) {
            throw new IllegalArgumentException("La reseña necesita un libro y un autor");
        }
        if (reviews.contains(this)) {
            return;   // the same review is never posted twice
        }
        this.date = new Date();
        reviews.add(this);
    }
    
        @Override
        public String toString() {
            return "Reseña{" + "id=" + id + ", puntuación=" + score + ", comentario=" + comment + ", date=" + date + ", book=" + book + ", customer=" + customer + '}';
        }
}
