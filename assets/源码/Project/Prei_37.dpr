program Prei_37;

uses
  Forms,
  Rei_37 in 'REI_37.PAS' {Rei40_37};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_37, Rei40_37);
  Application.Run;
end.
