package dev.vaidehi.rewind.service;

import dev.vaidehi.rewind.dto.Replay.*;
import dev.vaidehi.rewind.entity.Incident;
import dev.vaidehi.rewind.repository.IncidentRepository;
import dev.vaidehi.rewind.exception.IncidentMissing;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

@Service
@Transactional
public class IncidentService {
    private final IncidentRepository incidents;
    private final ReplayEngine engine;

    public IncidentService(IncidentRepository incidents, ReplayEngine engine) {
        this.incidents = incidents;
        this.engine = engine;
    }

    public Saved save(Trace trace) {
        return view(incidents.save(new Incident(trace)));
    }

    @Transactional(readOnly=true)
    public History list(int page) {
        var slice = incidents.findAllByOrderByIdDesc(PageRequest.of(page, 10));
        return new History(slice.getContent(), slice.hasNext());
    }

    @Transactional(readOnly=true)
    public Saved read(long id) { return view(find(id)); }

    public Saved rename(long id, Rename change) {
        Incident incident = find(id);
        incident.rename(change.title());
        return view(incident);
    }

    public void delete(long id) { incidents.delete(find(id)); }

    private Incident find(long id) {
        return incidents.findById(id).orElseThrow(IncidentMissing::new);
    }

    // Recompute from ordered source events with the current version of the engine.
    private Saved view(Incident incident) {
        Trace trace = incident.trace();
        return new Saved(incident.getId(), incident.getTitle(), trace, engine.replay(trace));
    }
}
