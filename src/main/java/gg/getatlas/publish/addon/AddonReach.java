package gg.getatlas.publish.addon;

import javax.inject.Inject;
import org.gradle.api.Action;
import org.gradle.api.DomainObjectSet;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.tasks.Nested;

/**
 * What the addon offers other addons, the addons it talks to, and the network databases and ports it asks for.
 */
public abstract class AddonReach {

    private final ObjectFactory objects;
    private final DomainObjectSet<AddonOffer> offers;
    private final DomainObjectSet<AddonTalk> talks;
    private final DomainObjectSet<AddonDatabase> databases;
    private final DomainObjectSet<AddonPort> ports;

    @Inject
    public AddonReach(ObjectFactory objects) {
        this.objects = objects;
        this.offers = objects.domainObjectSet(AddonOffer.class);
        this.talks = objects.domainObjectSet(AddonTalk.class);
        this.databases = objects.domainObjectSet(AddonDatabase.class);
        this.ports = objects.domainObjectSet(AddonPort.class);
    }

    /**
     * The calls the addon offers.
     *
     * @return the offers
     */
    @Nested
    public DomainObjectSet<AddonOffer> getOffers() {
        return this.offers;
    }

    /**
     * The addons this one talks to.
     *
     * @return the talks
     */
    @Nested
    public DomainObjectSet<AddonTalk> getTalks() {
        return this.talks;
    }

    /**
     * The network databases the install makes.
     *
     * @return the databases
     */
    @Nested
    public DomainObjectSet<AddonDatabase> getDatabases() {
        return this.databases;
    }

    /**
     * The ports the game part listens on.
     *
     * @return the ports
     */
    @Nested
    public DomainObjectSet<AddonPort> getPorts() {
        return this.ports;
    }

    /**
     * Offers a call that other addons make with {@code addons.call}.
     *
     * @param name the call's name, such as {@code ban}
     * @param configure sets its English and Dutch title and its icon
     */
    public void offer(String name, Action<? super AddonOffer> configure) {
        AddonOffer offer = this.objects.newInstance(AddonOffer.class);

        offer.getName().set(name);
        configure.execute(offer);
        this.offers.add(offer);
    }

    /**
     * Talks to another addon.
     *
     * @param addon the other addon's id, such as {@code acme/bans}
     * @param configure sets its name, the title and the calls and events
     */
    public void talksTo(String addon, Action<? super AddonTalk> configure) {
        AddonTalk talk = this.objects.newInstance(AddonTalk.class);

        talk.getAddon().set(addon);
        configure.execute(talk);
        this.talks.add(talk);
    }

    /**
     * Asks for a network database.
     *
     * @param name the name, such as {@code bans}
     * @param engine {@code postgres} or {@code valkey}
     */
    public void database(String name, String engine) {
        AddonDatabase database = this.objects.newInstance(AddonDatabase.class);

        database.getName().set(name);
        database.getEngine().set(engine);
        this.databases.add(database);
    }

    /**
     * Asks for a port the game part listens on.
     *
     * @param name the name, such as {@code query}
     * @param protocol {@code tcp} or {@code udp}
     * @param platform the platform whose servers listen, such as {@code velocity}
     */
    public void port(String name, String protocol, String platform) {
        AddonPort port = this.objects.newInstance(AddonPort.class);

        port.getName().set(name);
        port.getProtocol().set(protocol);
        port.getPlatform().set(platform);
        this.ports.add(port);
    }

    Manifest.Reach manifest() {
        return new Manifest.Reach(this.offers.stream().map(AddonOffer::manifest).toList(), this.talks.stream().map(AddonTalk::manifest).toList(),
                this.databases.stream().map(AddonDatabase::manifest).toList(), this.ports.stream().map(AddonPort::manifest).toList());
    }
}
