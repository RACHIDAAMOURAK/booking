package edu.campus.booking;

import java.time.zone.ZoneRules;
import java.time.zone.ZoneRulesException;
import java.time.zone.ZoneRulesProvider;
import java.util.NavigableMap;
import java.util.Set;

/**
 * Exposes the Campus timezone ID {@code Europe/Casablanca} as required by the
 * spec, backed by the IANA {@code Africa/Casablanca} rules when the JDK
 * timezone database does not include the Europe-prefixed alias.
 */
public class EuropeCasablancaZoneRulesProvider extends ZoneRulesProvider {

	public static final String CAMPUS_ZONE_ID = "Europe/Casablanca";
	private static final String CANONICAL_ZONE_ID = "Africa/Casablanca";

	@Override
	protected Set<String> provideZoneIds() {
		return Set.of(CAMPUS_ZONE_ID);
	}

	@Override
	protected ZoneRules provideRules(String zoneId, boolean forCaching) {
		if (!CAMPUS_ZONE_ID.equals(zoneId)) {
			throw new ZoneRulesException("Unknown time-zone ID: " + zoneId);
		}
		return ZoneRulesProvider.getRules(CANONICAL_ZONE_ID, forCaching);
	}

	@Override
	protected NavigableMap<String, ZoneRules> provideVersions(String zoneId) {
		if (!CAMPUS_ZONE_ID.equals(zoneId)) {
			throw new ZoneRulesException("Unknown time-zone ID: " + zoneId);
		}
		return ZoneRulesProvider.getVersions(CANONICAL_ZONE_ID);
	}

}
