package dev.vaidehi.rewind.repository;

import dev.vaidehi.rewind.entity.Incident;
import dev.vaidehi.rewind.dto.Replay.Summary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;

public interface IncidentRepository extends JpaRepository<Incident,Long> {
    Slice<Summary> findAllByOrderByIdDesc(Pageable page);
}
