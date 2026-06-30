package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.events.MissionActionEvent;

public interface MissionProgressUpdater {

    void onMissionAction(MissionActionEvent event);
}
