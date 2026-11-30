package com.grannyapp.bus

import com.grannyapp.Geo
import com.grannyapp.LatLon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class BusDataTest {
    private val siri = """
        <?xml version="1.0" encoding="UTF-8"?>
        <Siri xmlns="http://www.siri.org.uk/siri" version="2.0">
          <ServiceDelivery>
            <VehicleMonitoringDelivery>
              <VehicleActivity>
                <RecordedAtTime>2026-11-30T12:50:00+00:00</RecordedAtTime>
                <MonitoredVehicleJourney>
                  <LineRef>1</LineRef>
                  <DirectionRef>outbound</DirectionRef>
                  <PublishedLineName>1</PublishedLineName>
                  <OperatorRef>SCCU</OperatorRef>
                  <DestinationName>Preston_Bus_Station</DestinationName>
                  <VehicleLocation><Longitude>-2.6010</Longitude><Latitude>53.8300</Latitude></VehicleLocation>
                  <Bearing>240.0</Bearing>
                  <VehicleRef>19001</VehicleRef>
                </MonitoredVehicleJourney>
              </VehicleActivity>
              <VehicleActivity>
                <RecordedAtTime>2026-11-30T10:00:00+00:00</RecordedAtTime>
                <MonitoredVehicleJourney>
                  <LineRef>46</LineRef>
                  <OperatorRef>VISB</OperatorRef>
                  <VehicleLocation><Longitude>-2.70</Longitude><Latitude>53.76</Latitude></VehicleLocation>
                  <VehicleRef>9</VehicleRef>
                </MonitoredVehicleJourney>
              </VehicleActivity>
            </VehicleMonitoringDelivery>
          </ServiceDelivery>
        </Siri>
    """.trimIndent()

    @Test
    fun parsesLiveBusesAndDropsStaleOnes() {
        val buses = Siri.parse(siri.byteInputStream(), now = Instant.parse("2026-11-30T12:51:00Z"))
        assertEquals(1, buses.size)
        val b = buses[0]
        assertEquals("1", b.line)
        assertEquals("Preston Bus Station", b.destination)
        assertEquals("SCCU-19001", b.id)
        assertEquals(53.83, b.pos.lat, 1e-6)
        assertEquals(-2.601, b.pos.lon, 1e-6)
    }

    @Test
    fun boundingBoxIsLonLatOrder() {
        val box = AreaBox.around(LatLon(53.83, -2.60), 0.1, 0.2)
        assertEquals("-2.8000,53.7300,-2.4000,53.9300", box.toQuery())
    }

    @Test
    fun readsNaptanCsv() {
        val csv = sequenceOf(
            "﻿ATCOCode,NaptanCode,CommonName,Indicator,Street,Longitude,Latitude,StopType,Status",
            "2500IMG1441,lanapwg,\"Beech Drive, Longridge\",opp,Preston Road,-2.6050,53.8290,BCT,active",
            "2500OLD,x,Gone,,,-2.60,53.83,BCT,inactive",
            "2500RAIL,x,Station,,,-2.60,53.83,RLY,active",
            "2500FAR,x,Lancaster,,,-2.80,54.40,BCT,active",
        )
        val stops = NaptanCsv.parse(csv) { Geo.distanceMetres(it, Geo.LONGRIDGE) < 32_000 }
        assertEquals(1, stops.size)
        assertEquals("Beech Drive, Longridge, opp", stops[0].label)
        assertEquals("2500IMG1441", stops[0].atco)
    }

    @Test
    fun friendlyDistances() {
        assertEquals("150 yards", Geo.friendlyDistance(137.0))
        assertEquals("0.6 miles", Geo.friendlyDistance(1000.0))
        assertTrue(Geo.distanceMetres(Geo.LONGRIDGE, LatLon(53.7590, -2.7030)) in 9_000.0..11_000.0) // to Preston
    }
}
