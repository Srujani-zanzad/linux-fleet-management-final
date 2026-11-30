# ==============================================================================
# Demo SSH Node — LOCAL docker-compose ONLY
# ==============================================================================
# Simulated remote Linux hosts so the SSH onboarding form can be exercised
# without external servers. Built and run via docker-compose; do NOT push
# this image to any registry (the SSH password is applied from a build ARG
# and will exist in image layers).
# ==============================================================================

FROM ubuntu:22.04

# Password for fleetuser. Default is for local development only — never use
# in production or push images built with a real secret. Prefer overriding
# via docker-compose build args from FLEET_DEMO_SSH_PASSWORD in .env.
ARG FLEET_DEMO_SSH_PASSWORD=demopass

ENV DEBIAN_FRONTEND=noninteractive

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        openssh-server \
        python3 \
        python3-pip \
        sudo \
        ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /var/run/sshd \
    && ssh-keygen -A

# Create demo SSH user; password comes from build ARG (local-dev default only).
# Writable systemd unit dir + systemctl shim so onboarding can start the agent
# without a full systemd PID 1 (containers only run sshd).
COPY systemctl-shim.sh /usr/bin/systemctl
RUN useradd -m -s /bin/bash fleetuser \
    && echo "fleetuser:${FLEET_DEMO_SSH_PASSWORD}" | chpasswd \
    && echo "fleetuser ALL=(ALL) NOPASSWD:ALL" > /etc/sudoers.d/fleetuser \
    && chmod 440 /etc/sudoers.d/fleetuser \
    && mkdir -p /opt/fleet-agent /etc/systemd/system /var/lib/fleet-agent /var/log/fleet-agent \
    && chown -R fleetuser:fleetuser /opt/fleet-agent /etc/systemd/system /var/lib/fleet-agent /var/log/fleet-agent \
    && sed -i 's/\r$//' /usr/bin/systemctl \
    && chmod 755 /usr/bin/systemctl

# Allow password auth for onboarding demos (not for production images).
RUN sed -i 's/^#\?PasswordAuthentication.*/PasswordAuthentication yes/' /etc/ssh/sshd_config \
    && sed -i 's/^#\?PermitRootLogin.*/PermitRootLogin no/' /etc/ssh/sshd_config \
    && sed -i 's/^#\?UsePAM.*/UsePAM yes/' /etc/ssh/sshd_config \
    && echo "AllowUsers fleetuser" >> /etc/ssh/sshd_config

EXPOSE 22

# sshd in foreground so the container stays up
CMD ["/usr/sbin/sshd", "-D", "-e"]
