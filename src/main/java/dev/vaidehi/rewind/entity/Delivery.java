package dev.vaidehi.rewind.entity;

import jakarta.persistence.*;
import dev.vaidehi.rewind.dto.Replay.Refund;

@Entity
@Table(name="deliveries", uniqueConstraints=@UniqueConstraint(columnNames={"incident_id","step_no"}))
public class Delivery {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="incident_id")
    private Incident incident;
    @Column(name="step_no")
    private int sequenceNumber;
    private String deliveryId;
    private String refundId;
    private long paise;

    protected Delivery() {}
    Delivery(Incident incident, int position, Refund event) {
        this.incident = incident;
        sequenceNumber = position;
        deliveryId = event.deliveryId();
        refundId = event.refundId();
        paise = event.paise();
    }
    Refund refund() { return new Refund(deliveryId, refundId, paise); }
}
