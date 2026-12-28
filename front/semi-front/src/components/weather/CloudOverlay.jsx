import React, { useEffect, useRef } from 'react';

const CloudOverlay = ({ isCloudy = true, count = 6 }) => {
    const canvasRef = useRef(null);

    useEffect(() => {
        if (!isCloudy) return;

        const canvas = canvasRef.current;
        const ctx = canvas.getContext('2d');
        let animationFrameId;

        const resizeCanvas = () => {
            if (canvas && canvas.parentElement) {
                canvas.width = canvas.parentElement.clientWidth;
                canvas.height = canvas.parentElement.clientHeight;
            }
        };

        resizeCanvas();
        window.addEventListener('resize', resizeCanvas);

        const clouds = Array.from({ length: count }, (_, idx) => ({
            x: (canvas.width / count) * idx + Math.random() * 80,
            y: Math.random() * (canvas.height * 0.7) + 40,
            scale: Math.random() * 0.45 + 0.75,
            speed: Math.random() * 0.4 + 0.25,
            opacity: Math.random() * 0.2 + 0.55,
        }));

        const drawCloudShape = (x, y, scale, opacity) => {
            ctx.save();
            ctx.translate(x, y);
            ctx.scale(scale, scale);

            const puffs = [
                { cx: 0, cy: 0, r: 42 },
                { cx: 38, cy: -12, r: 52 },
                { cx: 82, cy: -5, r: 45 },
                { cx: 115, cy: 12, r: 34 },
                { cx: -32, cy: 12, r: 32 },
            ];

            ctx.fillStyle = `rgba(100, 116, 139, ${opacity * 0.45})`;
            ctx.beginPath();
            puffs.forEach((p) => {
                ctx.moveTo(p.cx, p.cy + 10);
                ctx.arc(p.cx, p.cy + 10, p.r, 0, Math.PI * 2);
            });
            ctx.fill();

            ctx.fillStyle = `rgba(226, 232, 240, ${opacity})`;
            ctx.beginPath();
            puffs.forEach((p) => {
                ctx.moveTo(p.cx, p.cy);
                ctx.arc(p.cx, p.cy, p.r, 0, Math.PI * 2);
            });
            ctx.fill();

            ctx.fillStyle = `rgba(255, 255, 255, ${opacity * 0.7})`;
            ctx.beginPath();
            puffs.slice(0, 3).forEach((p) => {
                ctx.moveTo(p.cx, p.cy - 5);
                ctx.arc(p.cx, p.cy - 5, p.r * 0.85, 0, Math.PI * 2);
            });
            ctx.fill();

            ctx.restore();
        };

        const render = () => {
            ctx.clearRect(0, 0, canvas.width, canvas.height);

            clouds.forEach((cloud) => {
                drawCloudShape(cloud.x, cloud.y, cloud.scale, cloud.opacity);

                cloud.x += cloud.speed;

                if (cloud.x - 100 * cloud.scale > canvas.width) {
                    cloud.x = -180 * cloud.scale;
                    cloud.y = Math.random() * (canvas.height * 0.75) + 40;
                }
            });

            animationFrameId = requestAnimationFrame(render);
        };

        render();

        return () => {
            window.removeEventListener('resize', resizeCanvas);
            cancelAnimationFrame(animationFrameId);
        };
    }, [isCloudy, count]);

    if (!isCloudy) return null;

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

export default CloudOverlay;
