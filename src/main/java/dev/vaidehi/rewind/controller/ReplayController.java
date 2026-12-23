package dev.vaidehi.rewind.controller;

import dev.vaidehi.rewind.dto.Replay.*;
import dev.vaidehi.rewind.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ReplayController {
    private final ReplayEngine engine;
    private final IncidentService history;

    public ReplayController(ReplayEngine engine, IncidentService history) {
        this.engine = engine;
        this.history = history;
    }

    @PostMapping("/replay")
    public Report replay(@Valid @RequestBody Trace trace) { return engine.replay(trace); }

    @PostMapping("/isolate")
    public Trace isolate(@Valid @RequestBody Trace trace) { return engine.isolate(trace); }

    @PostMapping("/incidents")
    @ResponseStatus(HttpStatus.CREATED)
    public Saved save(@Valid @RequestBody Trace trace) { return history.save(trace); }

    @GetMapping("/incidents")
    public History list(@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page) {
        return history.list(page);
    }

    @GetMapping("/incidents/{id}")
    public Saved read(@PathVariable long id) { return history.read(id); }

    @PatchMapping("/incidents/{id}")
    public Saved rename(@PathVariable long id, @Valid @RequestBody Rename change) {
        return history.rename(id, change);
    }

    @DeleteMapping("/incidents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { history.delete(id); }
}
