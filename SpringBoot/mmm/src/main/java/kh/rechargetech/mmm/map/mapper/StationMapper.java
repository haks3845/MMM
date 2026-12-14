package kh.rechargetech.mmm.map.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import kh.rechargetech.mmm.map.model.vo.ChargeStation;
import kh.rechargetech.mmm.map.model.vo.ChargerDetail;
import kh.rechargetech.mmm.map.model.vo.StationMapPin;

@Mapper
public interface StationMapper {
	int insertStationList(List<ChargeStation> stationList);

	List<StationMapPin> selectStations(@Param("minLat") double minLat, @Param("minLng") double minLng, @Param("maxLat") double maxLat, @Param("maxLng") double maxLng, @Param("plusDrOnly") String plusDrOnly);

	List<StationMapPin> selectGridClusters(@Param("minLat") double minLat, @Param("minLng") double minLng, @Param("maxLat") double maxLat, @Param("maxLng") double maxLng, @Param("plusDrOnly") String plusDrOnly);

	List<StationMapPin> selectSigunguClusters(@Param("minLat") double minLat, @Param("minLng") double minLng, @Param("maxLat") double maxLat, @Param("maxLng") double maxLng, @Param("plusDrOnly") String plusDrOnly);

	List<StationMapPin> selectSidoClusters(@Param("minLat") double minLat, @Param("minLng") double minLng, @Param("maxLat") double maxLat, @Param("maxLng") double maxLng, @Param("plusDrOnly") String plusDrOnly);

	List<ChargerDetail> selectChargersByStation(@Param("statId") String statId);

	Map<String, String>[] selectAllChargerStats();
}