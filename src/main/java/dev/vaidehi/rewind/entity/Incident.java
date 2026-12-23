package dev.vaidehi.rewind.entity;

import jakarta.persistence.*;
import java.util.*;
import dev.vaidehi.rewind.dto.Replay.*;

@Entity
@Table(name="incidents")
public class Incident {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false,length=70)
    private String title;
    private long captured;

    @OneToMany(mappedBy="incident", cascade=CascadeType.ALL, orphanRemoval=true)
    @OrderBy("sequenceNumber ASC")
    private List<Delivery> deliveries = new ArrayList<>();

    protected Incident() {}
    public Incident(Trace trace) {
        title = "Refund replay";
        captured = trace.captured();
        for (Refund event : trace.events())
            deliveries.add(new Delivery(this, deliveries.size()+1, event));
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void rename(String title) { this.title = title.strip(); }
    public Trace trace() {
        return new Trace(captured, deliveries.stream().map(Delivery::refund).toList());
    }
}
