using MashupDotnet.Data.Entities;
using Microsoft.EntityFrameworkCore;

namespace MashupDotnet.Data;

public sealed class BankDbContext(DbContextOptions<BankDbContext> options) : DbContext(options)
{
    public DbSet<ClienteEntity> Clientes => Set<ClienteEntity>();
    public DbSet<UsuarioEntity> Usuarios => Set<UsuarioEntity>();
    public DbSet<CuentaEntity> Cuentas => Set<CuentaEntity>();
    public DbSet<MovimientoEntity> Movimientos => Set<MovimientoEntity>();
    public DbSet<EstablecimientoEntity> Establecimientos => Set<EstablecimientoEntity>();
    public DbSet<CodigoQrEntity> CodigosQr => Set<CodigoQrEntity>();
    public DbSet<PagoEntity> Pagos => Set<PagoEntity>();
    public DbSet<AgenciaEntity> Agencias => Set<AgenciaEntity>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        var clientes = modelBuilder.Entity<ClienteEntity>();
        clientes.ToTable("clientes", "dbo");
        clientes.HasKey(x => x.IdCliente);
        clientes.Property(x => x.IdCliente).HasColumnName("id_cliente").ValueGeneratedOnAdd();
        clientes.Property(x => x.Identificacion).HasColumnName("identificacion").HasMaxLength(20).IsRequired();
        clientes.Property(x => x.Nombre).HasColumnName("nombre").HasMaxLength(80).IsRequired();
        clientes.Property(x => x.Apellido).HasColumnName("apellido").HasMaxLength(80).IsRequired();
        clientes.Property(x => x.Correo).HasColumnName("correo").HasMaxLength(120).IsRequired();
        clientes.Property(x => x.Telefono).HasColumnName("telefono").HasMaxLength(20);
        clientes.Property(x => x.FechaRegistro).HasColumnName("fecha_registro").HasColumnType("datetime2(0)").HasDefaultValueSql("SYSDATETIME()");
        clientes.HasIndex(x => x.Identificacion).IsUnique();
        clientes.HasIndex(x => x.Correo).IsUnique();

        var usuarios = modelBuilder.Entity<UsuarioEntity>();
        usuarios.ToTable("usuarios", "dbo");
        usuarios.HasKey(x => x.IdUsuario);
        usuarios.Property(x => x.IdUsuario).HasColumnName("id_usuario").ValueGeneratedOnAdd();
        usuarios.Property(x => x.ClienteId).HasColumnName("id_cliente");
        usuarios.Property(x => x.Username).HasColumnName("username").HasMaxLength(50).IsRequired();
        usuarios.Property(x => x.PasswordHash).HasColumnName("password_hash").HasMaxLength(255).IsRequired();
        usuarios.Property(x => x.Rol).HasColumnName("rol").HasMaxLength(20).HasDefaultValue("CLIENTE").IsRequired();
        usuarios.Property(x => x.Activo).HasColumnName("activo").HasDefaultValue(true).IsRequired();
        usuarios.HasIndex(x => x.ClienteId).IsUnique();
        usuarios.HasIndex(x => x.Username).IsUnique();
        usuarios.HasOne(x => x.Cliente).WithOne(x => x.Usuario).HasForeignKey<UsuarioEntity>(x => x.ClienteId).OnDelete(DeleteBehavior.Restrict);

        var cuentas = modelBuilder.Entity<CuentaEntity>();
        cuentas.ToTable("cuentas", "dbo");
        cuentas.HasKey(x => x.IdCuenta);
        cuentas.Property(x => x.IdCuenta).HasColumnName("id_cuenta").ValueGeneratedOnAdd();
        cuentas.Property(x => x.ClienteId).HasColumnName("id_cliente");
        cuentas.Property(x => x.NumeroCuenta).HasColumnName("numero_cuenta").HasMaxLength(30).IsRequired();
        cuentas.Property(x => x.Tipo).HasColumnName("tipo").HasMaxLength(30).IsRequired();
        cuentas.Property(x => x.Saldo).HasColumnName("saldo").HasPrecision(15, 2).HasDefaultValue(0m);
        cuentas.Property(x => x.Moneda).HasColumnName("moneda").HasMaxLength(3).HasDefaultValue("USD").IsRequired();
        cuentas.Property(x => x.Estado).HasColumnName("estado").HasMaxLength(20).HasDefaultValue("ACTIVA").IsRequired();
        cuentas.HasIndex(x => x.NumeroCuenta).IsUnique();
        cuentas.HasOne(x => x.Cliente).WithMany(x => x.Cuentas).HasForeignKey(x => x.ClienteId).OnDelete(DeleteBehavior.Restrict);

        var movimientos = modelBuilder.Entity<MovimientoEntity>();
        movimientos.ToTable("movimientos", "dbo");
        movimientos.HasKey(x => x.IdMovimiento);
        movimientos.Property(x => x.IdMovimiento).HasColumnName("id_movimiento").ValueGeneratedOnAdd();
        movimientos.Property(x => x.CuentaId).HasColumnName("id_cuenta");
        movimientos.Property(x => x.Tipo).HasColumnName("tipo").HasMaxLength(20).IsRequired();
        movimientos.Property(x => x.Valor).HasColumnName("valor").HasPrecision(15, 2);
        movimientos.Property(x => x.Fecha).HasColumnName("fecha").HasColumnType("datetime2(0)").HasDefaultValueSql("SYSDATETIME()");
        movimientos.Property(x => x.Descripcion).HasColumnName("descripcion").HasMaxLength(255);
        movimientos.Property(x => x.SaldoResultante).HasColumnName("saldo_resultante").HasPrecision(15, 2);
        movimientos.HasOne(x => x.Cuenta).WithMany(x => x.Movimientos).HasForeignKey(x => x.CuentaId).OnDelete(DeleteBehavior.Restrict);

        var establecimientos = modelBuilder.Entity<EstablecimientoEntity>();
        establecimientos.ToTable("establecimientos", "dbo");
        establecimientos.HasKey(x => x.IdEstablecimiento);
        establecimientos.Property(x => x.IdEstablecimiento).HasColumnName("id_establecimiento").ValueGeneratedOnAdd();
        establecimientos.Property(x => x.Nombre).HasColumnName("nombre").HasMaxLength(120).IsRequired();
        establecimientos.Property(x => x.Ruc).HasColumnName("ruc").HasMaxLength(20).IsRequired();
        establecimientos.Property(x => x.Direccion).HasColumnName("direccion").HasMaxLength(200);
        establecimientos.Property(x => x.Telefono).HasColumnName("telefono").HasMaxLength(20);
        establecimientos.Property(x => x.Correo).HasColumnName("correo").HasMaxLength(120);
        establecimientos.Property(x => x.CuentaReceptoraId).HasColumnName("id_cuenta_receptora");
        establecimientos.Property(x => x.Estado).HasColumnName("estado").HasMaxLength(20).HasDefaultValue("ACTIVO").IsRequired();
        establecimientos.Property(x => x.FechaRegistro).HasColumnName("fecha_registro").HasColumnType("datetime2(0)").HasDefaultValueSql("SYSDATETIME()");
        establecimientos.HasIndex(x => x.Ruc).IsUnique();
        establecimientos.HasIndex(x => x.CuentaReceptoraId).IsUnique();
        establecimientos.HasOne(x => x.CuentaReceptora).WithOne(x => x.EstablecimientoReceptor).HasForeignKey<EstablecimientoEntity>(x => x.CuentaReceptoraId).OnDelete(DeleteBehavior.Restrict);

        var codigosQr = modelBuilder.Entity<CodigoQrEntity>();
        codigosQr.ToTable("codigos_qr", "dbo");
        codigosQr.HasKey(x => x.IdQr);
        codigosQr.Property(x => x.IdQr).HasColumnName("id_qr").ValueGeneratedOnAdd();
        codigosQr.Property(x => x.EstablecimientoId).HasColumnName("id_establecimiento");
        codigosQr.Property(x => x.Token).HasColumnName("token").HasMaxLength(36).IsRequired();
        codigosQr.Property(x => x.Estado).HasColumnName("estado").HasMaxLength(20).HasDefaultValue("ACTIVO").IsRequired();
        codigosQr.Property(x => x.FechaCreacion).HasColumnName("fecha_creacion").HasColumnType("datetime2(0)").HasDefaultValueSql("SYSDATETIME()");
        codigosQr.Property(x => x.FechaExpiracion).HasColumnName("fecha_expiracion").HasColumnType("datetime2(0)");
        codigosQr.HasIndex(x => x.Token).IsUnique();
        codigosQr.HasOne(x => x.Establecimiento).WithMany(x => x.CodigosQr).HasForeignKey(x => x.EstablecimientoId).OnDelete(DeleteBehavior.Restrict);

        var pagos = modelBuilder.Entity<PagoEntity>();
        pagos.ToTable("pagos", "dbo", table => table.HasCheckConstraint("chk_pago_importe", "[importe] > 0"));
        pagos.HasKey(x => x.IdPago);
        pagos.Property(x => x.IdPago).HasColumnName("id_pago").ValueGeneratedOnAdd();
        pagos.Property(x => x.Referencia).HasColumnName("referencia").HasMaxLength(50).IsRequired();
        pagos.Property(x => x.ClienteId).HasColumnName("id_cliente");
        pagos.Property(x => x.CuentaOrigenId).HasColumnName("id_cuenta_origen");
        pagos.Property(x => x.EstablecimientoId).HasColumnName("id_establecimiento");
        pagos.Property(x => x.QrId).HasColumnName("id_qr");
        pagos.Property(x => x.Importe).HasColumnName("importe").HasPrecision(15, 2);
        pagos.Property(x => x.Moneda).HasColumnName("moneda").HasMaxLength(3).HasDefaultValue("USD").IsRequired();
        pagos.Property(x => x.Estado).HasColumnName("estado").HasMaxLength(20).HasDefaultValue("PENDIENTE").IsRequired();
        pagos.Property(x => x.ClaveIdempotencia).HasColumnName("clave_idempotencia").HasMaxLength(64).IsRequired();
        pagos.Property(x => x.FechaPago).HasColumnName("fecha_pago").HasColumnType("datetime2(0)");
        pagos.Property(x => x.FechaCreacion).HasColumnName("fecha_creacion").HasColumnType("datetime2(0)").HasDefaultValueSql("SYSDATETIME()");
        pagos.HasIndex(x => x.Referencia).IsUnique();
        pagos.HasIndex(x => x.ClaveIdempotencia).IsUnique();
        pagos.HasOne(x => x.Cliente).WithMany(x => x.Pagos).HasForeignKey(x => x.ClienteId).OnDelete(DeleteBehavior.Restrict);
        pagos.HasOne(x => x.CuentaOrigen).WithMany(x => x.PagosOrigen).HasForeignKey(x => x.CuentaOrigenId).OnDelete(DeleteBehavior.Restrict);
        pagos.HasOne(x => x.Establecimiento).WithMany(x => x.Pagos).HasForeignKey(x => x.EstablecimientoId).OnDelete(DeleteBehavior.Restrict);
        pagos.HasOne(x => x.CodigoQr).WithMany(x => x.Pagos).HasForeignKey(x => x.QrId).OnDelete(DeleteBehavior.Restrict);

        var agencias = modelBuilder.Entity<AgenciaEntity>();
        agencias.ToTable("agencias", "dbo");
        agencias.HasKey(x => x.IdAgencia);
        agencias.Property(x => x.IdAgencia).HasColumnName("id_agencia").ValueGeneratedOnAdd();
        agencias.Property(x => x.Codigo).HasColumnName("codigo").HasMaxLength(15).IsRequired();
        agencias.Property(x => x.Nombre).HasColumnName("nombre").HasMaxLength(100).IsRequired();
        agencias.Property(x => x.Direccion).HasColumnName("direccion").HasMaxLength(200).IsRequired();
        agencias.Property(x => x.Ciudad).HasColumnName("ciudad").HasMaxLength(80).IsRequired();
        agencias.Property(x => x.Provincia).HasColumnName("provincia").HasMaxLength(80).IsRequired();
        agencias.Property(x => x.Telefono).HasColumnName("telefono").HasMaxLength(20);
        agencias.Property(x => x.Correo).HasColumnName("correo").HasMaxLength(120);
        agencias.Property(x => x.Latitud).HasColumnName("latitud").HasPrecision(10, 7);
        agencias.Property(x => x.Longitud).HasColumnName("longitud").HasPrecision(10, 7);
        agencias.Property(x => x.Horario).HasColumnName("horario").HasMaxLength(150);
        agencias.Property(x => x.Servicios).HasColumnName("servicios").HasMaxLength(500);
        agencias.Property(x => x.Estado).HasColumnName("estado").HasMaxLength(20).HasDefaultValue("ACTIVA").IsRequired();
        agencias.Property(x => x.FechaRegistro).HasColumnName("fecha_registro").HasColumnType("datetime2(0)").HasDefaultValueSql("SYSDATETIME()");
        agencias.HasIndex(x => x.Codigo).IsUnique();
        agencias.HasIndex(x => x.Estado).HasDatabaseName("idx_agencia_estado");
    }
}
