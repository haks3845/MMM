import React, { useEffect, useRef } from 'react';

const SunnyOverlay = ({ isSunny = true }) => {
    const canvasRef = useRef(null);

    useEffect(() => {
        if (!isSunny) return;

        const canvas = canvasRef.current;
        const ctx = canvas.getContext('2d');
        let animationFrameId;
        let tick = 0;

        const resizeCanvas = () => {
            if (canvas && canvas.parentElement) {
                canvas.width = canvas.parentElement.clientWidth;
                canvas.height = canvas.parentElement.clientHeight;
            }
        };

        resizeCanvas();
        window.addEventListener('resize', resizeCanvas);

        const render = () => {
            ctx.clearRect(0, 0, canvas.width, canvas.height);
            tick += 0.012;

            const sunX = canvas.width - 90;
            const sunY = 90;
            const pulse = Math.sin(tick * 2) * 5;

            const outerGlow = ctx.createRadialGradient(sunX, sunY, 15, sunX, sunY, 260 + pulse);
            outerGlow.addColorStop(0, 'rgba(255, 190, 40, 0.55)');
            outerGlow.addColorStop(0.4, 'rgba(255, 170, 30, 0.22)');
            outerGlow.addColorStop(1, 'rgba(255, 170, 30, 0)');

            ctx.fillStyle = outerGlow;
            ctx.beginPath();
            ctx.arc(sunX, sunY, 260 + pulse, 0, Math.PI * 2);
            ctx.fill();

            ctx.save();
            ctx.translate(sunX, sunY);
            ctx.rotate(tick * 0.3);

            const rayCount = 12;
            for (let i = 0; i < rayCount; i++) {
                const angle = (i * Math.PI * 2) / rayCount;
                const rayLength = i % 2 === 0 ? 190 + pulse : 140 - pulse;
                const spread = 0.09;

                const rayGrad = ctx.createLinearGradient(0, 0, Math.cos(angle) * rayLength, Math.sin(angle) * rayLength);
                rayGrad.addColorStop(0, 'rgba(255, 180, 20, 0.42)');
                rayGrad.addColorStop(1, 'rgba(255, 180, 20, 0)');

                ctx.fillStyle = rayGrad;
                ctx.beginPath();
                ctx.moveTo(0, 0);
                ctx.lineTo(Math.cos(angle - spread) * rayLength, Math.sin(angle - spread) * rayLength);
                ctx.lineTo(Math.cos(angle + spread) * rayLength, Math.sin(angle + spread) * rayLength);
                ctx.closePath();
                ctx.fill();
            }
            ctx.restore();

            const coreGrad = ctx.createRadialGradient(sunX, sunY, 5, sunX, sunY, 38 + pulse * 0.4);
            coreGrad.addColorStop(0, 'rgba(255, 250, 210, 0.95)');
            coreGrad.addColorStop(0.6, 'rgba(255, 200, 50, 0.85)');
            coreGrad.addColorStop(1, 'rgba(255, 165, 0, 0)');

            ctx.fillStyle = coreGrad;
            ctx.beginPath();
            ctx.arc(sunX, sunY, 38 + pulse * 0.4, 0, Math.PI * 2);
            ctx.fill();

            const flares = [
                { dist: 160, radius: 14, alpha: 0.22 },
                { dist: 230, radius: 22, alpha: 0.14 },
            ];
            flares.forEach((f) => {
                const fx = sunX - f.dist * 0.85;
                const fy = sunY + f.dist * 0.55;
                ctx.fillStyle = `rgba(255, 200, 60, ${f.alpha})`;
                ctx.beginPath();
                ctx.arc(fx, fy, f.radius, 0, Math.PI * 2);
                ctx.fill();
            });

            animationFrameId = requestAnimationFrame(render);
        };

        render();

        return () => {
            window.removeEventListener('resize', resizeCanvas);
            cancelAnimationFrame(animationFrameId);
        };
    }, [isSunny]);

    if (!isSunny) return null;

    return (
        <canvas
            ref={canvasRef}
            style={{
                position: 'absolute',
                top: 0,
                left: 0,
                width: '100%',
                height: '100%',
                pointerEvents: 'none',
                zIndex: 10,
            }}
        />
    );
};

export default SunnyOverlay;
