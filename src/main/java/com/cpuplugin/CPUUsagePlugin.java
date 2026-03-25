package com.cpuplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.text.DecimalFormat;

public class CPUUsagePlugin extends JavaPlugin {
    
    private OperatingSystemMXBean osBean;
    private DecimalFormat df;
    
    @Override
    public void onEnable() {
        this.osBean = ManagementFactory.getOperatingSystemMXBean();
        this.df = new DecimalFormat("0.00");
        
        getLogger().info("CPU使用率插件已启用");
        
        // 注册命令
        this.getCommand("cpu").setExecutor(this);
        
        // 启动定时任务，每10秒记录一次CPU使用率
        new BukkitRunnable() {
            @Override
            public void run() {
                double cpuUsage = getCPUUsage();
                if (cpuUsage > 0) {
                    getLogger().info("当前CPU使用率: " + df.format(cpuUsage) + "%");
                }
            }
        }.runTaskTimer(this, 0L, 200L); // 10秒 = 200 ticks
    }
    
    @Override
    public void onDisable() {
        getLogger().info("CPU使用率插件已禁用");
    }
    
    /**
     * 获取系统CPU使用率
     * @return CPU使用率百分比，如果无法获取则返回-1
     */
    private double getCPUUsage() {
        try {
            if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
                com.sun.management.OperatingSystemMXBean sunOsBean = 
                    (com.sun.management.OperatingSystemMXBean) osBean;
                
                // 获取进程CPU使用率
                double processCpuLoad = sunOsBean.getProcessCpuLoad() * 100;
                
                // 获取系统CPU使用率
                double systemCpuLoad = sunOsBean.getSystemCpuLoad() * 100;
                
                // 返回系统CPU使用率，如果无效则返回进程CPU使用率
                if (!Double.isNaN(systemCpuLoad) && systemCpuLoad >= 0) {
                    return systemCpuLoad;
                } else if (!Double.isNaN(processCpuLoad) && processCpuLoad >= 0) {
                    return processCpuLoad;
                }
            }
            
            // 如果无法获取详细CPU信息，尝试获取系统负载
            double systemLoad = osBean.getSystemLoadAverage();
            if (systemLoad >= 0) {
                // 将负载转换为近似的CPU使用率百分比
                int availableProcessors = osBean.getAvailableProcessors();
                double approximateCpuUsage = (systemLoad / availableProcessors) * 100;
                return Math.min(approximateCpuUsage, 100); // 限制最大100%
            }
        } catch (Exception e) {
            getLogger().warning("获取CPU使用率时出错: " + e.getMessage());
        }
        
        return -1; // 无法获取
    }
    
    /**
     * 获取内存使用情况
     */
    private String getMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        
        double usedMB = usedMemory / (1024.0 * 1024.0);
        double maxMB = maxMemory / (1024.0 * 1024.0);
        
        return df.format(usedMB) + "MB / " + df.format(maxMB) + "MB (" + 
               df.format((usedMemory * 100.0) / maxMemory) + "%)";
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("cpu")) {
            return false;
        }
        
        if (!sender.hasPermission("cpuusage.use")) {
            sender.sendMessage(ChatColor.RED + "你没有权限使用此命令!");
            return true;
        }
        
        if (args.length == 0) {
            // 显示当前CPU使用率
            double cpuUsage = getCPUUsage();
            String memoryUsage = getMemoryUsage();
            
            sender.sendMessage(ChatColor.GOLD + "=== 服务器资源使用情况 ===");
            sender.sendMessage(ChatColor.GREEN + "CPU使用率: " + 
                (cpuUsage >= 0 ? ChatColor.YELLOW + df.format(cpuUsage) + "%" : ChatColor.RED + "无法获取"));
            sender.sendMessage(ChatColor.GREEN + "内存使用: " + ChatColor.YELLOW + memoryUsage);
            sender.sendMessage(ChatColor.GREEN + "可用处理器: " + ChatColor.YELLOW + osBean.getAvailableProcessors());
            sender.sendMessage(ChatColor.GREEN + "系统负载: " + ChatColor.YELLOW + 
                (osBean.getSystemLoadAverage() >= 0 ? df.format(osBean.getSystemLoadAverage()) : "无法获取"));
            
            // CPU使用率状态指示
            if (cpuUsage >= 0) {
                if (cpuUsage > 80) {
                    sender.sendMessage(ChatColor.RED + "⚠ CPU使用率过高!");
                } else if (cpuUsage > 60) {
                    sender.sendMessage(ChatColor.YELLOW + "⚠ CPU使用率较高");
                } else {
                    sender.sendMessage(ChatColor.GREEN + "✓ CPU使用率正常");
                }
            }
            
            return true;
        }
        
        if (args.length == 1 && args[0].equalsIgnoreCase("monitor")) {
            // 持续监控模式
            if (!sender.hasPermission("cpuusage.monitor")) {
                sender.sendMessage(ChatColor.RED + "你没有权限使用监控模式!");
                return true;
            }
            
            sender.sendMessage(ChatColor.GOLD + "开始监控CPU使用率... (输入 'stop' 停止)");
            
            new BukkitRunnable() {
                @Override
                public void run() {
                    double cpuUsage = getCPUUsage();
                    String message = ChatColor.GREEN + "CPU: " + 
                        (cpuUsage >= 0 ? ChatColor.YELLOW + df.format(cpuUsage) + "%" : ChatColor.RED + "无法获取");
                    
                    sender.sendMessage(message);
                }
            }.runTaskTimer(this, 0L, 40L); // 每2秒更新一次
            
            return true;
        }
        
        sender.sendMessage(ChatColor.RED + "用法: /cpu [monitor]");
        return true;
    }
}