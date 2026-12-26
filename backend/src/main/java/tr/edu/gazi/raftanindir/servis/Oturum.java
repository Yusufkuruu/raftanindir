package tr.edu.gazi.raftanindir.servis;

import tr.edu.gazi.raftanindir.varlik.Kullanici;

import java.io.Serializable;

/** Oturumda saklanan kimlik. */
public record Oturum(Long id, Kullanici.Rol rol) implements Serializable {
}
