function enrich_container_metadata(tag, timestamp, record)
    local source = record["source"] or ""
    local container_id = source:match("/containers/([^/]+)/")
    local service_name = record["serviceName"] or record["service"]
    local hostname = os.getenv("HOSTNAME")

    if hostname then
        hostname = hostname:lower()
    end

    if container_id and hostname and #hostname >= 12 and hostname:match("^%x+$")
        and container_id:sub(1, #hostname) == hostname then
        return -1, timestamp, record
    end

    if not record["serviceName"] and service_name then
        record["serviceName"] = service_name
    end

    if container_id then
        record["container_id"] = container_id
    end

    if service_name then
        local container_name = tostring(service_name)
        if container_name:sub(1, 4) ~= "olp-" then
            container_name = "olp-" .. container_name
        end
        record["container_name"] = container_name
    elseif container_id then
        record["container_name"] = container_id
    end

    return 2, timestamp, record
end
